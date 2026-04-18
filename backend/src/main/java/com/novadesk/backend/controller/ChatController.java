package com.novadesk.backend.controller;

import com.novadesk.backend.common.ApiResponse;
import com.novadesk.backend.dto.ChatRequest;
import com.novadesk.backend.dto.FeedbackRequest;
import com.novadesk.backend.security.SecurityUtils;
import com.novadesk.backend.service.ChatService;
import com.novadesk.backend.vo.MessageVo;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping(value = "/chat/send", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter send(@RequestBody ChatRequest request) {
        return chatService.send(SecurityUtils.getLoginUser().getUserId(), request);
    }

    @PostMapping("/chat/{conversationId}/stop")
    public ApiResponse<Void> stop(@PathVariable("conversationId") Long conversationId) {
        chatService.stop(SecurityUtils.getLoginUser().getUserId(), conversationId);
        return ApiResponse.success();
    }

    @PostMapping("/messages/{id}/regenerate")
    public ApiResponse<MessageVo> regenerate(@PathVariable("id") Long id) {
        return ApiResponse.success(chatService.regenerate(SecurityUtils.getLoginUser().getUserId(), id));
    }

    @PutMapping("/messages/{id}/feedback")
    public ApiResponse<Void> feedback(@PathVariable("id") Long id, @RequestBody FeedbackRequest request) {
        chatService.feedback(SecurityUtils.getLoginUser().getUserId(), id, request.getFeedback());
        return ApiResponse.success();
    }
}
