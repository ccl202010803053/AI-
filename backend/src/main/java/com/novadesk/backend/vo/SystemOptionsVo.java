package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SystemOptionsVo {

    private List<String> models;
    private List<String> promptTemplates;
    private List<String> recommendedQuestions;
}
