package com.novadesk.backend.service;

import com.novadesk.backend.vo.SourceVo;

import java.util.List;

public interface RetrievalService {

    List<SourceVo> retrieve(Long userId, String prompt);
}
