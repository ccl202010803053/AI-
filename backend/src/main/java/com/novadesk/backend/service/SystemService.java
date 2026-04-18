package com.novadesk.backend.service;

import java.util.List;

public interface SystemService {

    List<String> getModels();

    List<String> getPromptTemplates();

    List<String> getRecommendedQuestions();
}
