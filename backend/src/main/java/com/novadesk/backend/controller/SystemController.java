package com.novadesk.backend.controller;

import com.novadesk.backend.common.ApiResponse;
import com.novadesk.backend.service.SystemService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/models")
    public ApiResponse<List<String>> models() {
        return ApiResponse.success(systemService.getModels());
    }

    @GetMapping("/prompt-templates")
    public ApiResponse<List<String>> promptTemplates() {
        return ApiResponse.success(systemService.getPromptTemplates());
    }

    @GetMapping("/recommended-questions")
    public ApiResponse<List<String>> recommendedQuestions() {
        return ApiResponse.success(systemService.getRecommendedQuestions());
    }
}
