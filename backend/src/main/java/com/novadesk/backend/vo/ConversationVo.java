package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ConversationVo {

    private Long id;
    private String title;
    private String model;
    private Boolean pinned;
    private Boolean favorite;
    private Long messageCount;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
