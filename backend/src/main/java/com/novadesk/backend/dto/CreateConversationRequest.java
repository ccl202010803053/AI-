package com.novadesk.backend.dto;

import lombok.Data;

@Data
public class CreateConversationRequest {

    private String title;
    private String model;
}
