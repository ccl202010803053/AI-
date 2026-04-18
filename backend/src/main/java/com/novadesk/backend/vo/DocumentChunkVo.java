package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class DocumentChunkVo {

    private Long id;
    private Integer chunkIndex;
    private String title;
    private String content;
    private Integer page;
}
