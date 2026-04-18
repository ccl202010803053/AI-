package com.novadesk.backend.service;

import com.novadesk.backend.dto.DocumentQueryRequest;
import com.novadesk.backend.dto.UpdateDocumentStatusRequest;
import com.novadesk.backend.vo.DocumentVo;
import com.novadesk.backend.vo.PageVo;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentService {

    PageVo<DocumentVo> getDocuments(Long userId, DocumentQueryRequest request);

    DocumentVo getDocumentDetail(Long userId, Long documentId);

    DocumentVo upload(Long userId, MultipartFile file, String name, String category, String type, String description, String content);

    void deleteDocument(Long userId, Long documentId);

    DocumentVo rebuildDocument(Long userId, Long documentId);

    DocumentVo updateDocumentEnabled(Long userId, Long documentId, Boolean enabled);
}
