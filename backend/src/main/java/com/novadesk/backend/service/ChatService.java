package com.novadesk.backend.service;

import com.novadesk.backend.dto.ChatRequest;
import com.novadesk.backend.vo.MessageVo;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface ChatService {

    SseEmitter send(Long userId, ChatRequest request);

    void stop(Long userId, Long conversationId);

    MessageVo regenerate(Long userId, Long messageId);

    void feedback(Long userId, Long messageId, String feedback);
}
