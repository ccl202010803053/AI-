package com.novadesk.backend.service.impl;

import com.novadesk.backend.config.AppProperties;
import com.novadesk.backend.entity.DocumentChunk;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class DocumentProcessingSupport {

    private final AppProperties appProperties;

    public DocumentProcessingSupport(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public String inferType(String fileName) {
        String lower = StringUtils.defaultString(fileName).toLowerCase();
        if (lower.endsWith(".pdf")) return "PDF";
        if (lower.endsWith(".docx")) return "DOCX";
        if (lower.endsWith(".md")) return "MD";
        if (lower.endsWith(".txt")) return "TXT";
        return "TXT";
    }

    public String normalizeContent(String rawContent) {
        String normalized = StringUtils.defaultString(rawContent)
            .replace("\u0000", " ")
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replaceAll("[\\t\\x0B\\f]+", " ")
            .replaceAll("[ ]{2,}", " ")
            .replaceAll("\\n{3,}", "\n\n")
            .trim();
        return normalized;
    }

    public List<DocumentChunk> splitChunks(Long documentId, String rawContent) {
        String normalized = normalizeContent(rawContent);
        if (StringUtils.isBlank(normalized)) {
            return List.of();
        }

        List<String> paragraphs = splitParagraphs(normalized);
        int chunkSize = Math.max(80, appProperties.getRetrieval().getChunkSize());
        int overlap = Math.max(0, Math.min(chunkSize / 2, appProperties.getRetrieval().getChunkOverlap()));

        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String paragraph : paragraphs) {
            String value = paragraph.trim();
            if (value.isEmpty()) {
                continue;
            }
            if (current.length() == 0) {
                current.append(value);
                continue;
            }
            if (current.length() + value.length() + 1 <= chunkSize) {
                current.append('\n').append(value);
            } else {
                chunks.add(current.toString());
                current = new StringBuilder(buildOverlapText(current.toString(), overlap));
                if (current.length() > 0 && current.charAt(current.length() - 1) != '\n') {
                    current.append('\n');
                }
                current.append(value);
            }
        }
        if (current.length() > 0) {
            chunks.add(current.toString());
        }

        List<DocumentChunk> entities = new ArrayList<>();
        for (int i = 0; i < chunks.size(); i++) {
            String chunkText = chunks.get(i).trim();
            if (chunkText.isEmpty()) {
                continue;
            }
            DocumentChunk chunk = new DocumentChunk();
            chunk.setDocumentId(documentId);
            chunk.setChunkIndex(i + 1);
            chunk.setContent(chunkText);
            chunk.setKeywordSummary(buildKeywordSummary(chunkText));
            chunk.setPageNo(i + 1);
            chunk.setCreatedAt(LocalDateTime.now());
            entities.add(chunk);
        }
        return entities;
    }

    public String buildKeywordSummary(String content) {
        Set<String> keywords = new LinkedHashSet<>();
        String normalized = normalizeContent(content).toLowerCase();
        for (String token : normalized.split("[^\\p{IsHan}a-z0-9]+")) {
            if (token.length() >= 2) {
                keywords.add(token);
            }
            if (keywords.size() >= 8) {
                break;
            }
        }
        return StringUtils.abbreviate(String.join(", ", keywords), 120);
    }

    public String computeHash(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (Exception exception) {
            return Integer.toHexString(new String(bytes, StandardCharsets.UTF_8).hashCode());
        }
    }

    private List<String> splitParagraphs(String text) {
        List<String> parts = new ArrayList<>();
        String[] paragraphs = text.split("\\n\\n");
        for (String paragraph : paragraphs) {
            String value = paragraph.trim();
            if (value.isEmpty()) {
                continue;
            }
            if (value.length() <= Math.max(80, appProperties.getRetrieval().getChunkSize())) {
                parts.add(value);
                continue;
            }
            String[] sentences = value.split("(?<=[。！？.!?；;])");
            StringBuilder builder = new StringBuilder();
            for (String sentence : sentences) {
                String item = sentence.trim();
                if (item.isEmpty()) {
                    continue;
                }
                if (builder.length() + item.length() + 1 <= Math.max(80, appProperties.getRetrieval().getChunkSize())) {
                    if (builder.length() > 0) builder.append(' ');
                    builder.append(item);
                } else {
                    parts.add(builder.toString());
                    builder = new StringBuilder(item);
                }
            }
            if (builder.length() > 0) {
                parts.add(builder.toString());
            }
        }
        return parts;
    }

    private String buildOverlapText(String previousChunk, int overlap) {
        if (overlap <= 0 || previousChunk.length() <= overlap) {
            return previousChunk;
        }
        return previousChunk.substring(previousChunk.length() - overlap);
    }
}
