package com.novadesk.backend.service.impl;

import com.novadesk.backend.dto.CreateConversationRequest;
import com.novadesk.backend.dto.UpdateConversationRequest;
import com.novadesk.backend.entity.Conversation;
import com.novadesk.backend.entity.Message;
import com.novadesk.backend.repository.ConversationRepository;
import com.novadesk.backend.repository.DocumentChunkRepository;
import com.novadesk.backend.repository.DocumentRepository;
import com.novadesk.backend.repository.MessageRepository;
import com.novadesk.backend.repository.MessageSourceRepository;
import com.novadesk.backend.service.ConversationService;
import com.novadesk.backend.vo.ConversationDetailVo;
import com.novadesk.backend.vo.ConversationVo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ConversationServiceImpl extends ServiceSupport implements ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MessageSourceRepository messageSourceRepository;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final OwnershipGuard ownershipGuard;

    public ConversationServiceImpl(ConversationRepository conversationRepository,
                                   MessageRepository messageRepository,
                                   MessageSourceRepository messageSourceRepository,
                                   DocumentRepository documentRepository,
                                   DocumentChunkRepository documentChunkRepository,
                                   OwnershipGuard ownershipGuard) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.messageSourceRepository = messageSourceRepository;
        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.ownershipGuard = ownershipGuard;
    }

    @Override
    public List<ConversationVo> getConversations(Long userId) {
        return conversationRepository.findByUserIdOrderByPinnedDescUpdatedAtDesc(userId).stream()
            .map(item -> toConversationVo(item, messageRepository.countByConversationId(item.getId())))
            .toList();
    }

    @Override
    @Transactional
    public ConversationVo createConversation(Long userId, CreateConversationRequest request) {
        Conversation conversation = new Conversation();
        conversation.setUserId(userId);
        conversation.setTitle(StringUtils.defaultIfBlank(request.getTitle(), "新的对话"));
        conversation.setModel(StringUtils.defaultIfBlank(request.getModel(), "qwen2.5:7b-instruct"));
        conversation.setPinned(false);
        conversation.setFavorite(false);
        conversation.setLastMessageAt(LocalDateTime.now());
        Conversation saved = conversationRepository.save(conversation);
        return toConversationVo(saved, 0);
    }

    @Override
    @Transactional
    public ConversationVo updateConversation(Long userId, Long conversationId, UpdateConversationRequest request) {
        Conversation conversation = ownershipGuard.requireConversationOwner(userId, conversationId);
        if (request.getTitle() != null) conversation.setTitle(request.getTitle());
        if (request.getModel() != null) conversation.setModel(request.getModel());
        if (request.getPinned() != null) conversation.setPinned(request.getPinned());
        if (request.getFavorite() != null) conversation.setFavorite(request.getFavorite());
        Conversation saved = conversationRepository.save(conversation);
        return toConversationVo(saved, messageRepository.countByConversationId(saved.getId()));
    }

    @Override
    @Transactional
    public void deleteConversation(Long userId, Long conversationId) {
        Conversation conversation = ownershipGuard.requireConversationOwner(userId, conversationId);
        List<Long> messageIds = messageRepository.findByConversationId(conversationId).stream()
            .map(Message::getId)
            .toList();
        if (!messageIds.isEmpty()) {
            messageSourceRepository.deleteByMessageIdIn(messageIds);
        }
        messageRepository.deleteByConversationId(conversationId);
        conversationRepository.delete(conversation);
    }

    @Override
    public ConversationDetailVo getMessages(Long userId, Long conversationId) {
        ownershipGuard.requireConversationOwner(userId, conversationId);
        List<Message> messages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
        return ConversationDetailVo.builder()
            .conversationId(conversationId)
            .messages(toMessageVos(messages, messageSourceRepository, documentRepository, documentChunkRepository))
            .build();
    }
}
