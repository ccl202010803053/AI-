package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class MessageVo {

    private Long id;
    private String role;
    private String content;
    private String status;
    private String feedback;
    private Integer tokens;
    private String model;
    private LocalDateTime createdAt;
    private List<SourceVo> sources;
}
