package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class PageVo<T> {

    private List<T> list;
    private Long total;
    private List<String> categories;
}
