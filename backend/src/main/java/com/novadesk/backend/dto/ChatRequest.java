package com.novadesk.backend.dto;

import lombok.Data;

@Data
public class ChatRequest {

    private Long conversationId;
    private String prompt;
    private String model;
}
