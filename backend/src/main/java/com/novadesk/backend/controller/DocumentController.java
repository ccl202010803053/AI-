package com.novadesk.backend.controller;

import com.novadesk.backend.common.ApiResponse;
import com.novadesk.backend.dto.DocumentQueryRequest;
import com.novadesk.backend.dto.UpdateDocumentStatusRequest;
import com.novadesk.backend.security.SecurityUtils;
import com.novadesk.backend.service.DocumentService;
import com.novadesk.backend.vo.DocumentVo;
import com.novadesk.backend.vo.PageVo;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    public ApiResponse<PageVo<DocumentVo>> list(DocumentQueryRequest request) {
        return ApiResponse.success(documentService.getDocuments(SecurityUtils.getLoginUser().getUserId(), request));
    }

    @GetMapping("/{id}")
    public ApiResponse<DocumentVo> detail(@PathVariable("id") Long id) {
        return ApiResponse.success(documentService.getDocumentDetail(SecurityUtils.getLoginUser().getUserId(), id));
    }

    @PostMapping("/upload")
    public ApiResponse<DocumentVo> upload(@RequestPart(value = "file", required = false) MultipartFile file,
                                          @RequestParam(value = "name", required = false) String name,
                                          @RequestParam(value = "category", required = false) String category,
                                          @RequestParam(value = "type", required = false) String type,
                                          @RequestParam(value = "description", required = false) String description,
                                          @RequestParam(value = "content", required = false) String content) {
        return ApiResponse.success(documentService.upload(SecurityUtils.getLoginUser().getUserId(), file, name, category, type, description, content));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        documentService.deleteDocument(SecurityUtils.getLoginUser().getUserId(), id);
        return ApiResponse.success();
    }

    @PostMapping("/{id}/rebuild")
    public ApiResponse<DocumentVo> rebuild(@PathVariable("id") Long id) {
        return ApiResponse.success(documentService.rebuildDocument(SecurityUtils.getLoginUser().getUserId(), id));
    }

    @PutMapping("/{id}/enabled")
    public ApiResponse<DocumentVo> updateEnabled(@PathVariable("id") Long id, @RequestBody UpdateDocumentStatusRequest request) {
        return ApiResponse.success(documentService.updateDocumentEnabled(SecurityUtils.getLoginUser().getUserId(), id, request.getEnabled()));
    }
}
