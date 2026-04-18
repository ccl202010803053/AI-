package com.novadesk.backend.controller;

import com.novadesk.backend.common.ApiResponse;
import com.novadesk.backend.dto.CreateConversationRequest;
import com.novadesk.backend.dto.UpdateConversationRequest;
import com.novadesk.backend.security.SecurityUtils;
import com.novadesk.backend.service.ConversationService;
import com.novadesk.backend.vo.ConversationDetailVo;
import com.novadesk.backend.vo.ConversationVo;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping
    public ApiResponse<List<ConversationVo>> list() {
        return ApiResponse.success(conversationService.getConversations(SecurityUtils.getLoginUser().getUserId()));
    }

    @PostMapping
    public ApiResponse<ConversationVo> create(@RequestBody CreateConversationRequest request) {
        return ApiResponse.success(conversationService.createConversation(SecurityUtils.getLoginUser().getUserId(), request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ConversationVo> update(@PathVariable("id") Long id, @RequestBody UpdateConversationRequest request) {
        return ApiResponse.success(conversationService.updateConversation(SecurityUtils.getLoginUser().getUserId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        conversationService.deleteConversation(SecurityUtils.getLoginUser().getUserId(), id);
        return ApiResponse.success();
    }

    @GetMapping("/{id}/messages")
    public ApiResponse<ConversationDetailVo> messages(@PathVariable("id") Long id) {
        return ApiResponse.success(conversationService.getMessages(SecurityUtils.getLoginUser().getUserId(), id));
    }
}
