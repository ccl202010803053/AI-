package com.novadesk.backend.service.impl;

import com.novadesk.backend.entity.Conversation;
import com.novadesk.backend.entity.Document;
import com.novadesk.backend.entity.Message;
import com.novadesk.backend.exception.BizException;
import com.novadesk.backend.repository.ConversationRepository;
import com.novadesk.backend.repository.DocumentRepository;
import com.novadesk.backend.repository.MessageRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OwnershipGuardTest {

    @Test
    void shouldRejectConversationOwnedByOtherUser() {
        ConversationRepository conversationRepository = mock(ConversationRepository.class);
        MessageRepository messageRepository = mock(MessageRepository.class);
        DocumentRepository documentRepository = mock(DocumentRepository.class);
        OwnershipGuard guard = new OwnershipGuard(conversationRepository, messageRepository, documentRepository);

        Conversation conversation = new Conversation();
        conversation.setId(10L);
        conversation.setUserId(2L);
        when(conversationRepository.findById(10L)).thenReturn(Optional.of(conversation));

        assertThrows(BizException.class, () -> guard.requireConversationOwner(1L, 10L));
    }

    @Test
    void shouldRejectMessageOwnedByOtherUser() {
        ConversationRepository conversationRepository = mock(ConversationRepository.class);
        MessageRepository messageRepository = mock(MessageRepository.class);
        DocumentRepository documentRepository = mock(DocumentRepository.class);
        OwnershipGuard guard = new OwnershipGuard(conversationRepository, messageRepository, documentRepository);

        Message message = new Message();
        message.setId(11L);
        message.setConversationId(20L);
        Conversation conversation = new Conversation();
        conversation.setId(20L);
        conversation.setUserId(3L);
        when(messageRepository.findById(11L)).thenReturn(Optional.of(message));
        when(conversationRepository.findById(20L)).thenReturn(Optional.of(conversation));

        assertThrows(BizException.class, () -> guard.requireMessageOwner(1L, 11L));
    }

    @Test
    void shouldRejectDocumentOwnedByOtherUser() {
        ConversationRepository conversationRepository = mock(ConversationRepository.class);
        MessageRepository messageRepository = mock(MessageRepository.class);
        DocumentRepository documentRepository = mock(DocumentRepository.class);
        OwnershipGuard guard = new OwnershipGuard(conversationRepository, messageRepository, documentRepository);

        Document document = new Document();
        document.setId(30L);
        document.setUserId(9L);
        when(documentRepository.findById(30L)).thenReturn(Optional.of(document));

        assertThrows(BizException.class, () -> guard.requireDocumentOwner(1L, 30L));
    }
}
