package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class AnnouncementVo {

    private Long id;
    private String title;
    private String content;
    private String level;
    private LocalDateTime createdAt;
}
