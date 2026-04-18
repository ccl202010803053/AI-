package com.novadesk.backend.service.impl;

import com.novadesk.backend.entity.*;
import com.novadesk.backend.repository.*;
import com.novadesk.backend.vo.*;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

public abstract class ServiceSupport {

    protected UserProfileVo toUserProfile(User user) {
        return UserProfileVo.builder()
            .id(user.getId())
            .account(user.getAccount())
            .name(user.getName())
            .role(user.getRole())
            .avatar(user.getAvatar())
            .team(user.getTeam())
            .bio(user.getBio())
            .defaultModel(user.getDefaultModel())
            .theme(user.getTheme())
            .build();
    }

    protected ConversationVo toConversationVo(Conversation conversation, long messageCount) {
        return ConversationVo.builder()
            .id(conversation.getId())
            .title(conversation.getTitle())
            .model(conversation.getModel())
            .pinned(conversation.getPinned())
            .favorite(conversation.getFavorite())
            .messageCount(messageCount)
            .lastMessageAt(conversation.getLastMessageAt())
            .createdAt(conversation.getCreatedAt())
            .updatedAt(conversation.getUpdatedAt())
            .build();
    }

    protected List<MessageVo> toMessageVos(List<Message> messages,
                                           MessageSourceRepository messageSourceRepository,
                                           DocumentRepository documentRepository,
                                           DocumentChunkRepository documentChunkRepository) {
        Map<Long, Document> documentMap = documentRepository.findAll().stream()
            .collect(Collectors.toMap(Document::getId, item -> item));
        Map<Long, DocumentChunk> chunkMap = documentChunkRepository.findAll().stream()
            .collect(Collectors.toMap(DocumentChunk::getId, item -> item));
        return messages.stream().map(message -> {
            List<SourceVo> sources = messageSourceRepository.findByMessageIdOrderByScoreDesc(message.getId()).stream()
                .map(source -> {
                    Document document = documentMap.get(source.getDocumentId());
                    DocumentChunk chunk = chunkMap.get(source.getChunkId());
                    List<String> keywords = StringUtils.isBlank(source.getMatchedKeywords()) ? List.of() :
                        Arrays.stream(source.getMatchedKeywords().split(",")).filter(StringUtils::isNotBlank).toList();
                    return SourceVo.builder()
                        .sourceId(source.getDocumentId() + "_" + source.getChunkId())
                        .documentId(source.getDocumentId())
                        .chunkId(source.getChunkId())
                        .title(document == null ? "未知文档" : document.getName())
                        .snippet(source.getSnippet())
                        .score(source.getScore())
                        .scoreDetail("关键词覆盖 + 标题命中综合得分")
                        .category(document == null ? "" : document.getCategory())
                        .page(chunk == null ? null : chunk.getPageNo())
                        .type(document == null ? "" : document.getType())
                        .matchedKeywords(keywords)
                        .build();
                })
                .toList();
            return MessageVo.builder()
                .id(message.getId())
                .role(message.getRole())
                .content(message.getContent())
                .status(message.getStatus())
                .feedback(message.getFeedback())
                .tokens(message.getTokenCount())
                .model(message.getModel())
                .createdAt(message.getCreatedAt())
                .sources(sources)
                .build();
        }).toList();
    }
}
