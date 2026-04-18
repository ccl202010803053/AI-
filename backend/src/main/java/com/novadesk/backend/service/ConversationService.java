package com.novadesk.backend.service;

import com.novadesk.backend.dto.CreateConversationRequest;
import com.novadesk.backend.dto.UpdateConversationRequest;
import com.novadesk.backend.vo.ConversationDetailVo;
import com.novadesk.backend.vo.ConversationVo;

import java.util.List;

public interface ConversationService {

    List<ConversationVo> getConversations(Long userId);

    ConversationVo createConversation(Long userId, CreateConversationRequest request);

    ConversationVo updateConversation(Long userId, Long conversationId, UpdateConversationRequest request);

    void deleteConversation(Long userId, Long conversationId);

    ConversationDetailVo getMessages(Long userId, Long conversationId);
}
