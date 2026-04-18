package com.novadesk.backend.service.impl;

import com.novadesk.backend.entity.Conversation;
import com.novadesk.backend.entity.Document;
import com.novadesk.backend.entity.Message;
import com.novadesk.backend.exception.BizException;
import com.novadesk.backend.repository.ConversationRepository;
import com.novadesk.backend.repository.DocumentRepository;
import com.novadesk.backend.repository.MessageRepository;
import org.springframework.stereotype.Component;

@Component
public class OwnershipGuard {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final DocumentRepository documentRepository;

    public OwnershipGuard(ConversationRepository conversationRepository,
                          MessageRepository messageRepository,
                          DocumentRepository documentRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.documentRepository = documentRepository;
    }

    public Conversation requireConversationOwner(Long userId, Long conversationId) {
        Conversation conversation = conversationRepository.findById(conversationId)
            .orElseThrow(() -> new BizException(4040, "Conversation not found"));
        if (!conversation.getUserId().equals(userId)) {
            throw new BizException(4030, "No permission to access this conversation");
        }
        return conversation;
    }

    public Message requireMessageOwner(Long userId, Long messageId) {
        Message message = messageRepository.findById(messageId)
            .orElseThrow(() -> new BizException(4040, "Message not found"));
        requireConversationOwner(userId, message.getConversationId());
        return message;
    }

    public Document requireDocumentOwner(Long userId, Long documentId) {
        Document document = documentRepository.findById(documentId)
            .orElseThrow(() -> new BizException(4040, "Document not found"));
        if (!document.getUserId().equals(userId)) {
            throw new BizException(4030, "No permission to access this document");
        }
        return document;
    }
}
