package com.novadesk.backend.dto;

import lombok.Data;

@Data
public class DocumentQueryRequest {

    private String keyword;
    private String category;
    private String status;
    private Integer page = 1;
    private Integer pageSize = 8;
}
