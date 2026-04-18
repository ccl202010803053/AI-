package com.novadesk.backend.service.impl;

import com.novadesk.backend.config.AppProperties;
import com.novadesk.backend.repository.PromptTemplateRepository;
import com.novadesk.backend.repository.RecommendedQuestionRepository;
import com.novadesk.backend.service.SystemService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SystemServiceImpl implements SystemService {

    private final AppProperties appProperties;
    private final PromptTemplateRepository promptTemplateRepository;
    private final RecommendedQuestionRepository recommendedQuestionRepository;

    public SystemServiceImpl(AppProperties appProperties, PromptTemplateRepository promptTemplateRepository,
                             RecommendedQuestionRepository recommendedQuestionRepository) {
        this.appProperties = appProperties;
        this.promptTemplateRepository = promptTemplateRepository;
        this.recommendedQuestionRepository = recommendedQuestionRepository;
    }

    @Override
    public List<String> getModels() {
        return List.of(appProperties.getLlm().getModel(), "qwen2.5:7b-instruct", "llama3.1:8b");
    }

    @Override
    public List<String> getPromptTemplates() {
        return promptTemplateRepository.findAllByOrderByCreatedAtDesc().stream().map(item -> item.getContent()).toList();
    }

    @Override
    public List<String> getRecommendedQuestions() {
        return recommendedQuestionRepository.findAllByOrderBySortOrderAscIdAsc().stream().map(item -> item.getContent()).toList();
    }
}
