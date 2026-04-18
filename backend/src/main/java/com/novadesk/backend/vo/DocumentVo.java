package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class DocumentVo {

    private Long id;
    private String name;
    private String category;
    private String type;
    private String size;
    private String status;
    private String description;
    private String filePath;
    private String parseError;
    private String contentHash;
    private String rawContent;
    private Integer chunkCount;
    private Integer hitCount;
    private Boolean enabled;
    private LocalDateTime uploadTime;
    private LocalDateTime updatedAt;
    private List<DocumentChunkVo> chunks;
}
