package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SourceVo {

    private String sourceId;
    private Long documentId;
    private Long chunkId;
    private String title;
    private String snippet;
    private Double score;
    private String scoreDetail;
    private String category;
    private Integer page;
    private String type;
    private List<String> matchedKeywords;
}
