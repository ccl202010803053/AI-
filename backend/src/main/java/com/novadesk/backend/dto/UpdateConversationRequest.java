package com.novadesk.backend.dto;

import lombok.Data;

@Data
public class UpdateConversationRequest {

    private String title;
    private String model;
    private Boolean pinned;
    private Boolean favorite;
}
