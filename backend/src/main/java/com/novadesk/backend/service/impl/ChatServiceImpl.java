package com.novadesk.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.novadesk.backend.config.AppProperties;
import com.novadesk.backend.dto.ChatRequest;
import com.novadesk.backend.entity.Conversation;
import com.novadesk.backend.entity.Message;
import com.novadesk.backend.entity.MessageSource;
import com.novadesk.backend.exception.BizException;
import com.novadesk.backend.repository.ConversationRepository;
import com.novadesk.backend.repository.DocumentChunkRepository;
import com.novadesk.backend.repository.DocumentRepository;
import com.novadesk.backend.repository.MessageRepository;
import com.novadesk.backend.repository.MessageSourceRepository;
import com.novadesk.backend.service.ChatService;
import com.novadesk.backend.service.RetrievalService;
import com.novadesk.backend.vo.MessageVo;
import com.novadesk.backend.vo.SourceVo;
import jakarta.annotation.PreDestroy;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class ChatServiceImpl extends ServiceSupport implements ChatService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MessageSourceRepository messageSourceRepository;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final RetrievalService retrievalService;
    private final LlmClient llmClient;
    private final AppProperties appProperties;
    private final OwnershipGuard ownershipGuard;
    private final GenerationTaskRegistry generationTaskRegistry;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ExecutorService streamExecutor = Executors.newCachedThreadPool();

    public ChatServiceImpl(ConversationRepository conversationRepository,
                           MessageRepository messageRepository,
                           MessageSourceRepository messageSourceRepository,
                           DocumentRepository documentRepository,
                           DocumentChunkRepository documentChunkRepository,
                           RetrievalService retrievalService,
                           LlmClient llmClient,
                           AppProperties appProperties,
                           OwnershipGuard ownershipGuard,
                           GenerationTaskRegistry generationTaskRegistry) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.messageSourceRepository = messageSourceRepository;
        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.retrievalService = retrievalService;
        this.llmClient = llmClient;
        this.appProperties = appProperties;
        this.ownershipGuard = ownershipGuard;
        this.generationTaskRegistry = generationTaskRegistry;
    }

    @Override
    public SseEmitter send(Long userId, ChatRequest request) {
        if (StringUtils.isBlank(request.getPrompt())) {
            throw new BizException(4001, "Prompt cannot be empty");
        }
        Conversation conversation = getOrCreateConversation(userId, request);
        String resolvedModel = StringUtils.defaultIfBlank(request.getModel(), conversation.getModel());
        Message userMessage = saveMessage(conversation.getId(), "user", request.getPrompt(), "success", null, 80, resolvedModel);

        conversation.setLastMessageAt(LocalDateTime.now());
        if ("新的对话".equals(conversation.getTitle())) {
            conversation.setTitle(StringUtils.abbreviate(request.getPrompt(), 16));
        }
        conversation.setModel(resolvedModel);
        conversation = conversationRepository.save(conversation);
        final Conversation activeConversation = conversation;

        List<SourceVo> sources = retrievalService.retrieve(userId, request.getPrompt());
        String llmPrompt = buildPrompt(activeConversation.getId(), request.getPrompt(), sources, userMessage.getId());

        Message assistant = saveMessage(activeConversation.getId(), "assistant", "", "pending", null, 0, resolvedModel);
        GenerationTaskRegistry.GenerationTaskHandle handle = generationTaskRegistry.register(activeConversation.getId(), assistant.getId());

        SseEmitter emitter = new SseEmitter(600000L);
        emitter.onCompletion(() -> cancelAndCleanup(handle));
        emitter.onTimeout(() -> cancelAndCleanup(handle));
        emitter.onError(error -> cancelAndCleanup(handle));
        sendEvent(emitter, "start", Map.of("conversationId", activeConversation.getId(), "messageId", assistant.getId()));

        handle.setFuture(streamExecutor.submit(() -> doStream(emitter, activeConversation, assistant, llmPrompt, resolvedModel, sources, handle)));
        return emitter;
    }

    @Override
    @Transactional
    public void stop(Long userId, Long conversationId) {
        ownershipGuard.requireConversationOwner(userId, conversationId);
        GenerationTaskRegistry.GenerationTaskHandle handle = generationTaskRegistry.get(conversationId);
        if (handle != null) {
            handle.cancel();
        }
        messageRepository.findById(handle != null ? handle.getTaskId() : -1L).ifPresent(message -> {
            if ("pending".equals(message.getStatus()) || "streaming".equals(message.getStatus())) {
                message.setStatus("stopped");
                messageRepository.save(message);
            }
        });
    }

    @Override
    @Transactional
    public MessageVo regenerate(Long userId, Long messageId) {
        Message message = ownershipGuard.requireMessageOwner(userId, messageId);
        Conversation conversation = ownershipGuard.requireConversationOwner(userId, message.getConversationId());
        List<Message> history = messageRepository.findByConversationIdOrderByCreatedAtAsc(message.getConversationId());
        Message previousUser = null;
        for (Message item : history) {
            if (item.getCreatedAt().isBefore(message.getCreatedAt()) && "user".equals(item.getRole())) {
                previousUser = item;
            }
        }
        if (previousUser == null) {
            throw new BizException("No user question found for regeneration");
        }
        messageSourceRepository.deleteByMessageIdIn(List.of(messageId));
        messageRepository.delete(message);

        List<SourceVo> sources = retrievalService.retrieve(userId, previousUser.getContent());
        String model = StringUtils.defaultIfBlank(conversation.getModel(), appProperties.getLlm().getModel());
        String prompt = buildPrompt(previousUser.getConversationId(), previousUser.getContent(), sources, previousUser.getId());
        Message assistant = saveMessage(previousUser.getConversationId(), "assistant", "", "streaming", null, 0, model);

        LlmClient.LlmResult result = llmClient.streamChat(model, prompt, chunk -> {
        }, () -> false, cleanup -> {
        });

        assistant.setContent(result.content());
        assistant.setStatus("success");
        assistant.setTokenCount(result.tokens());
        messageRepository.save(assistant);
        saveSources(assistant.getId(), sources);
        incrementDocumentHit(sources);
        return toMessageVos(List.of(assistant), messageSourceRepository, documentRepository, documentChunkRepository).get(0);
    }

    @Override
    @Transactional
    public void feedback(Long userId, Long messageId, String feedback) {
        Message message = ownershipGuard.requireMessageOwner(userId, messageId);
        message.setFeedback(feedback);
        messageRepository.save(message);
    }

    private void doStream(SseEmitter emitter, Conversation conversation, Message assistant, String llmPrompt,
                          String model, List<SourceVo> sources, GenerationTaskRegistry.GenerationTaskHandle handle) {
        assistant.setStatus("streaming");
        messageRepository.save(assistant);
        StringBuilder streamedContent = new StringBuilder();
        try {
            LlmClient.LlmResult result = llmClient.streamChat(model, llmPrompt, chunk -> {
                if (handle.isCancelled()) {
                    return;
                }
                streamedContent.append(chunk);
                emitAssistantChunk(emitter, assistant.getId(), chunk);
            }, handle, handle::onCancel);

            if (handle.isCancelled()) {
                markStopped(assistant, streamedContent.toString());
                sendEvent(emitter, "stopped", Map.of("messageId", assistant.getId()));
                emitter.complete();
                return;
            }

            assistant.setContent(result.content());
            assistant.setStatus("success");
            assistant.setTokenCount(result.tokens());
            messageRepository.save(assistant);
            saveSources(assistant.getId(), sources);
            incrementDocumentHit(sources);
            conversation.setLastMessageAt(LocalDateTime.now());
            conversationRepository.save(conversation);
            MessageVo done = toMessageVos(List.of(assistant), messageSourceRepository, documentRepository, documentChunkRepository).get(0);
            sendEvent(emitter, "done", done);
            emitter.complete();
        } catch (Exception exception) {
            if (handle.isCancelled()) {
                markStopped(assistant, streamedContent.toString());
                sendEvent(emitter, "stopped", Map.of("messageId", assistant.getId()));
                emitter.complete();
            } else {
                assistant.setContent(streamedContent.toString());
                assistant.setStatus("failed");
                messageRepository.save(assistant);
                sendEvent(emitter, "error", Map.of("message", StringUtils.defaultIfBlank(exception.getMessage(), "Generation failed")));
                emitter.complete();
            }
        } finally {
            generationTaskRegistry.clear(conversation.getId(), assistant.getId());
        }
    }

    private void markStopped(Message assistant, String content) {
        assistant.setContent(content);
        assistant.setStatus("stopped");
        messageRepository.save(assistant);
    }

    private void emitAssistantChunk(SseEmitter emitter, Long messageId, String chunk) {
        if (StringUtils.isBlank(chunk)) {
            return;
        }
        int step = Math.max(1, Math.min(4, chunk.length()));
        for (int start = 0; start < chunk.length(); start += step) {
            int end = Math.min(chunk.length(), start + step);
            sendEvent(emitter, "chunk", Map.of("message_id", messageId, "content", chunk.substring(start, end)));
        }
    }

    private String buildPrompt(Long conversationId, String prompt, List<SourceVo> sources, Long currentQuestionMessageId) {
        List<Message> history = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        int startIndex = Math.max(0, history.size() - appProperties.getRetrieval().getHistorySize());
        String historyText = history.stream()
            .skip(startIndex)
            .filter(item -> !item.getId().equals(currentQuestionMessageId))
            .map(item -> ("user".equals(item.getRole()) ? "用户" : "助手") + "：" + item.getContent())
            .reduce((a, b) -> a + "\n\n" + b)
            .orElse("暂无");
        String sourceText = sources.isEmpty()
            ? "未命中知识库资料，请明确说明无法从知识库确认。"
            : sources.stream()
            .map(item -> "资料：" + item.getTitle()
                + "\n分类：" + item.getCategory()
                + "\n命中关键词：" + String.join("、", item.getMatchedKeywords())
                + "\n片段：" + item.getSnippet())
            .reduce((a, b) -> a + "\n\n" + b)
            .orElse("");
        return """
            你是知识库 AI 助手，请优先基于给定资料回答。
            1. 优先引用知识库内容，不要编造。
            2. 如果命中不足，明确说明知识库未覆盖。
            3. 输出使用 Markdown，结构尽量清晰。
            历史对话：
            %s

            检索资料：
            %s

            当前问题：
            %s
            """.formatted(historyText, sourceText, prompt);
    }

    private void saveSources(Long messageId, List<SourceVo> sources) {
        List<MessageSource> entities = sources.stream().map(source -> {
            MessageSource item = new MessageSource();
            item.setMessageId(messageId);
            item.setDocumentId(source.getDocumentId());
            item.setChunkId(source.getChunkId());
            item.setScore(source.getScore());
            item.setSnippet(source.getSnippet());
            item.setMatchedKeywords(String.join(",", source.getMatchedKeywords()));
            item.setCreatedAt(LocalDateTime.now());
            return item;
        }).toList();
        messageSourceRepository.saveAll(entities);
    }

    private void incrementDocumentHit(List<SourceVo> sources) {
        for (SourceVo source : sources) {
            documentRepository.findById(source.getDocumentId()).ifPresent(document -> {
                document.setHitCount((document.getHitCount() == null ? 0 : document.getHitCount()) + 1);
                documentRepository.save(document);
            });
        }
    }

    private Conversation getOrCreateConversation(Long userId, ChatRequest request) {
        if (request.getConversationId() == null) {
            Conversation conversation = new Conversation();
            conversation.setUserId(userId);
            conversation.setTitle("新的对话");
            conversation.setModel(StringUtils.defaultIfBlank(request.getModel(), appProperties.getLlm().getModel()));
            conversation.setPinned(false);
            conversation.setFavorite(false);
            conversation.setLastMessageAt(LocalDateTime.now());
            return conversationRepository.save(conversation);
        }
        return ownershipGuard.requireConversationOwner(userId, request.getConversationId());
    }

    private Message saveMessage(Long conversationId, String role, String content, String status,
                                String feedback, Integer tokenCount, String model) {
        Message message = new Message();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content);
        message.setStatus(status);
        message.setFeedback(feedback);
        message.setTokenCount(tokenCount);
        message.setModel(model);
        return messageRepository.save(message);
    }

    private void sendEvent(SseEmitter emitter, String event, Object data) {
        try {
            emitter.send(SseEmitter.event().name(event).data(objectMapper.writeValueAsString(data)));
        } catch (IOException ignored) {
        }
    }

    private void cancelAndCleanup(GenerationTaskRegistry.GenerationTaskHandle handle) {
        handle.cancel();
        generationTaskRegistry.clear(handle.getConversationId(), handle.getTaskId());
    }

    @PreDestroy
    public void shutdown() {
        streamExecutor.shutdownNow();
    }
}
