package com.novadesk.backend.service.impl;

import com.novadesk.backend.config.AppProperties;
import com.novadesk.backend.dto.DocumentQueryRequest;
import com.novadesk.backend.entity.Document;
import com.novadesk.backend.entity.DocumentChunk;
import com.novadesk.backend.exception.BizException;
import com.novadesk.backend.repository.DocumentChunkRepository;
import com.novadesk.backend.repository.DocumentRepository;
import com.novadesk.backend.repository.MessageSourceRepository;
import com.novadesk.backend.service.DocumentService;
import com.novadesk.backend.vo.DocumentChunkVo;
import com.novadesk.backend.vo.DocumentVo;
import com.novadesk.backend.vo.PageVo;
import org.apache.commons.lang3.StringUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final MessageSourceRepository messageSourceRepository;
    private final OwnershipGuard ownershipGuard;
    private final DocumentProcessingSupport documentProcessingSupport;
    private final AppProperties appProperties;

    public DocumentServiceImpl(DocumentRepository documentRepository,
                               DocumentChunkRepository documentChunkRepository,
                               MessageSourceRepository messageSourceRepository,
                               OwnershipGuard ownershipGuard,
                               DocumentProcessingSupport documentProcessingSupport,
                               AppProperties appProperties) {
        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.messageSourceRepository = messageSourceRepository;
        this.ownershipGuard = ownershipGuard;
        this.documentProcessingSupport = documentProcessingSupport;
        this.appProperties = appProperties;
    }

    @Override
    public PageVo<DocumentVo> getDocuments(Long userId, DocumentQueryRequest request) {
        Specification<Document> specification = (root, query, cb) -> {
            List<jakarta.persistence.criteria.Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (StringUtils.isNotBlank(request.getKeyword())) {
                String keyword = "%" + request.getKeyword().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), keyword),
                    cb.like(cb.lower(root.get("description")), keyword),
                    cb.like(cb.lower(root.get("rawContent")), keyword)
                ));
            }
            if (StringUtils.isNotBlank(request.getCategory())) {
                predicates.add(cb.equal(root.get("category"), request.getCategory()));
            }
            if (StringUtils.isNotBlank(request.getStatus())) {
                predicates.add(cb.equal(root.get("status"), request.getStatus()));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
        Page<Document> page = documentRepository.findAll(specification, PageRequest.of(request.getPage() - 1, request.getPageSize()));
        List<String> categories = documentRepository.findByUserId(userId).stream()
            .map(Document::getCategory)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .toList();
        return PageVo.<DocumentVo>builder()
            .list(page.getContent().stream().map(item -> toDocumentVo(item, false)).toList())
            .total(page.getTotalElements())
            .categories(categories)
            .build();
    }

    @Override
    public DocumentVo getDocumentDetail(Long userId, Long documentId) {
        return toDocumentVo(ownershipGuard.requireDocumentOwner(userId, documentId), true);
    }

    @Override
    @Transactional
    public DocumentVo upload(Long userId, MultipartFile file, String name, String category, String type, String description, String content) {
        if ((file == null || file.isEmpty()) && StringUtils.isBlank(content)) {
            throw new BizException("Please upload a file or provide document content");
        }

        byte[] contentBytes = readUploadBytes(file, content);
        String hash = documentProcessingSupport.computeHash(contentBytes);
        if (Boolean.TRUE.equals(appProperties.getUpload().getDeduplicate())) {
            Document duplicate = documentRepository.findByUserIdAndContentHash(userId, hash).orElse(null);
            if (duplicate != null) {
                return toDocumentVo(duplicate, true);
            }
        }

        String originalName = StringUtils.defaultIfBlank(name, file != null ? file.getOriginalFilename() : "inline-content.md");
        Document document = new Document();
        document.setUserId(userId);
        document.setName(originalName);
        document.setCategory(StringUtils.defaultIfBlank(category, "产品手册"));
        document.setType(resolveType(type, originalName));
        document.setSize(String.format("%.1f KB", Math.max(1, contentBytes.length) / 1024.0));
        document.setStatus("processing");
        document.setDescription(StringUtils.defaultIfBlank(description, "Uploaded knowledge document"));
        document.setHitCount(0);
        document.setChunkCount(0);
        document.setEnabled(true);
        document.setContentHash(hash);
        document = documentRepository.save(document);

        try {
            String filePath = saveOriginalFile(userId, document.getId(), file, originalName, contentBytes);
            document.setFilePath(filePath);
            processDocument(document, file, content);
            return toDocumentVo(documentRepository.save(document), true);
        } catch (Exception exception) {
            document.setStatus("failed");
            document.setParseError(StringUtils.abbreviate(StringUtils.defaultIfBlank(exception.getMessage(), "Document parse failed"), 900));
            document.setChunkCount(0);
            documentRepository.save(document);
            return toDocumentVo(document, true);
        }
    }

    @Override
    @Transactional
    public void deleteDocument(Long userId, Long documentId) {
        Document document = ownershipGuard.requireDocumentOwner(userId, documentId);
        documentChunkRepository.deleteByDocumentId(document.getId());
        messageSourceRepository.deleteByDocumentId(document.getId());
        documentRepository.delete(document);
    }

    @Override
    @Transactional
    public DocumentVo rebuildDocument(Long userId, Long documentId) {
        Document document = ownershipGuard.requireDocumentOwner(userId, documentId);
        documentChunkRepository.deleteByDocumentId(document.getId());
        document.setStatus("processing");
        document.setParseError(null);
        document.setChunkCount(0);
        documentRepository.save(document);

        try {
            processDocument(document, null, document.getRawContent());
        } catch (Exception exception) {
            document.setStatus("failed");
            document.setParseError(StringUtils.abbreviate(StringUtils.defaultIfBlank(exception.getMessage(), "Document rebuild failed"), 900));
            document.setChunkCount(0);
        }
        return toDocumentVo(documentRepository.save(document), true);
    }

    @Override
    @Transactional
    public DocumentVo updateDocumentEnabled(Long userId, Long documentId, Boolean enabled) {
        Document document = ownershipGuard.requireDocumentOwner(userId, documentId);
        document.setEnabled(Boolean.TRUE.equals(enabled));
        return toDocumentVo(documentRepository.save(document), false);
    }

    private void processDocument(Document document, MultipartFile file, String inlineContent) throws Exception {
        String rawContent = StringUtils.defaultIfBlank(inlineContent, extractContent(document, file));
        rawContent = documentProcessingSupport.normalizeContent(rawContent);
        if (StringUtils.isBlank(rawContent)) {
            throw new BizException("Document content is empty after parsing");
        }

        List<DocumentChunk> chunks = documentProcessingSupport.splitChunks(document.getId(), rawContent);
        if (chunks.isEmpty()) {
            throw new BizException("Document content is empty after chunk splitting");
        }

        document.setRawContent(rawContent);
        document.setStatus("available");
        document.setParseError(null);
        document.setChunkCount(chunks.size());
        documentRepository.save(document);
        documentChunkRepository.saveAll(chunks);
    }

    private byte[] readUploadBytes(MultipartFile file, String content) {
        try {
            if (file != null && !file.isEmpty()) {
                return file.getBytes();
            }
            return StringUtils.defaultString(content).getBytes(StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new BizException("Failed to read uploaded file");
        }
    }

    private String saveOriginalFile(Long userId, Long documentId, MultipartFile file, String originalName, byte[] bytes) throws IOException {
        Path uploadRoot = Path.of(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
        Files.createDirectories(uploadRoot);
        String extension = "";
        int extensionIndex = originalName.lastIndexOf('.');
        if (extensionIndex >= 0) {
            extension = originalName.substring(extensionIndex);
        }
        Path target = uploadRoot.resolve(userId + "-" + documentId + "-" + UUID.randomUUID() + extension);
        if (file != null && !file.isEmpty()) {
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } else {
            Files.write(target, bytes);
        }
        return target.toString();
    }

    private String resolveType(String incomingType, String fileName) {
        String inferred = documentProcessingSupport.inferType(fileName);
        if (StringUtils.isBlank(incomingType)) {
            return inferred;
        }
        String normalized = incomingType.trim().toUpperCase();
        return switch (normalized) {
            case "PDF", "DOCX", "TXT", "MD" -> inferred;
            default -> inferred;
        };
    }

    private String extractContent(Document document, MultipartFile uploadFile) throws Exception {
        if (StringUtils.isNotBlank(document.getFilePath())) {
            Path path = Path.of(document.getFilePath());
            if (Files.exists(path)) {
                return extractContentByType(document.getType(), Files.readAllBytes(path));
            }
        }
        if (uploadFile != null && !uploadFile.isEmpty()) {
            return extractContentByType(document.getType(), uploadFile.getBytes());
        }
        throw new BizException("Document source file is missing");
    }

    private String extractContentByType(String type, byte[] bytes) throws Exception {
        return switch (StringUtils.defaultString(type).toUpperCase()) {
            case "PDF" -> parsePdf(bytes);
            case "DOCX" -> parseDocx(bytes);
            case "MD", "TXT" -> new String(bytes, StandardCharsets.UTF_8);
            default -> new String(bytes, StandardCharsets.UTF_8);
        };
    }

    private String parsePdf(byte[] bytes) throws IOException {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String parseDocx(byte[] bytes) throws IOException {
        try (InputStream inputStream = new java.io.ByteArrayInputStream(bytes); XWPFDocument document = new XWPFDocument(inputStream)) {
            StringBuilder builder = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                if (StringUtils.isNotBlank(paragraph.getText())) {
                    builder.append(paragraph.getText()).append('\n');
                }
            }
            return builder.toString();
        }
    }

    private DocumentVo toDocumentVo(Document document, boolean withChunks) {
        List<DocumentChunkVo> chunks = withChunks
            ? documentChunkRepository.findByDocumentIdOrderByChunkIndexAsc(document.getId()).stream()
            .map(chunk -> DocumentChunkVo.builder()
                .id(chunk.getId())
                .chunkIndex(chunk.getChunkIndex())
                .title("Chunk " + chunk.getChunkIndex())
                .content(chunk.getContent())
                .page(chunk.getPageNo())
                .build())
            .toList()
            : List.of();
        return DocumentVo.builder()
            .id(document.getId())
            .name(document.getName())
            .category(document.getCategory())
            .type(document.getType())
            .size(document.getSize())
            .status(document.getStatus())
            .description(document.getDescription())
            .filePath(document.getFilePath())
            .parseError(document.getParseError())
            .contentHash(document.getContentHash())
            .rawContent(document.getRawContent())
            .chunkCount(document.getChunkCount())
            .hitCount(document.getHitCount())
            .enabled(document.getEnabled())
            .uploadTime(document.getCreatedAt())
            .updatedAt(document.getUpdatedAt())
            .chunks(chunks)
            .build();
    }
}
