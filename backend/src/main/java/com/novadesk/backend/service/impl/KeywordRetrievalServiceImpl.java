package com.novadesk.backend.service.impl;

import com.novadesk.backend.config.AppProperties;
import com.novadesk.backend.entity.Document;
import com.novadesk.backend.entity.DocumentChunk;
import com.novadesk.backend.repository.DocumentChunkRepository;
import com.novadesk.backend.repository.DocumentRepository;
import com.novadesk.backend.service.RetrievalService;
import com.novadesk.backend.vo.SourceVo;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class KeywordRetrievalServiceImpl implements RetrievalService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final AppProperties appProperties;

    public KeywordRetrievalServiceImpl(DocumentRepository documentRepository,
                                       DocumentChunkRepository documentChunkRepository,
                                       AppProperties appProperties) {
        this.documentRepository = documentRepository;
        this.documentChunkRepository = documentChunkRepository;
        this.appProperties = appProperties;
    }

    @Override
    public List<SourceVo> retrieve(Long userId, String prompt) {
        List<String> keywords = extractKeywords(prompt);
        if (keywords.isEmpty()) {
            return List.of();
        }

        List<SourceVo> candidates = new ArrayList<>();
        for (Document document : documentRepository.findByUserId(userId)) {
            if (!Boolean.TRUE.equals(document.getEnabled()) || !"available".equalsIgnoreCase(document.getStatus())) {
                continue;
            }
            List<DocumentChunk> chunks = documentChunkRepository.findByDocumentIdOrderByChunkIndexAsc(document.getId());
            for (DocumentChunk chunk : chunks) {
                ScoreResult scoreResult = score(document, chunk, keywords);
                if (scoreResult.score() <= 0D) {
                    continue;
                }
                candidates.add(SourceVo.builder()
                    .sourceId(document.getId() + "_" + chunk.getId())
                    .documentId(document.getId())
                    .chunkId(chunk.getId())
                    .title(document.getName())
                    .snippet(buildSnippet(chunk.getContent(), scoreResult.matchedKeywords()))
                    .score(scoreResult.score())
                    .scoreDetail(scoreResult.detail())
                    .category(document.getCategory())
                    .page(chunk.getPageNo())
                    .type(document.getType())
                    .matchedKeywords(scoreResult.matchedKeywords())
                    .build());
            }
        }

        return candidates.stream()
            .sorted(Comparator.comparing(SourceVo::getScore).reversed())
            .limit(appProperties.getRetrieval().getTopK())
            .toList();
    }

    private ScoreResult score(Document document, DocumentChunk chunk, List<String> keywords) {
        String title = normalize(document.getName());
        String category = normalize(document.getCategory());
        String summary = normalize(chunk.getKeywordSummary());
        String body = normalize(chunk.getContent());

        List<String> matched = keywords.stream()
            .filter(keyword -> title.contains(keyword) || category.contains(keyword) || summary.contains(keyword) || body.contains(keyword))
            .distinct()
            .toList();
        if (matched.isEmpty()) {
            return new ScoreResult(0D, List.of(), "No keyword match");
        }

        long titleHits = matched.stream().filter(title::contains).count();
        long categoryHits = matched.stream().filter(category::contains).count();
        long summaryHits = matched.stream().filter(summary::contains).count();
        long bodyHits = matched.stream().filter(body::contains).count();
        double coverage = matched.size() * 1.0 / keywords.size();
        double score = coverage * 0.45
            + (titleHits * 1.0 / keywords.size()) * 0.25
            + (categoryHits * 1.0 / keywords.size()) * 0.1
            + (summaryHits * 1.0 / keywords.size()) * 0.1
            + (bodyHits * 1.0 / keywords.size()) * 0.1;

        return new ScoreResult(
            round(Math.min(score, 1D)),
            matched,
            String.format(Locale.ROOT, "coverage %.0f%%, title %.0f%%, summary %.0f%%",
                coverage * 100,
                titleHits * 100.0 / keywords.size(),
                summaryHits * 100.0 / keywords.size())
        );
    }

    private List<String> extractKeywords(String prompt) {
        String normalized = normalize(prompt);
        Set<String> terms = new LinkedHashSet<>();
        for (String item : normalized.split("\\s+")) {
            if (item.length() >= 2) {
                terms.add(item);
            }
        }
        String chineseOnly = normalized.replaceAll("[^\\u4e00-\\u9fa5]", "");
        for (int size = 2; size <= 4; size++) {
            for (int i = 0; i <= chineseOnly.length() - size; i++) {
                terms.add(chineseOnly.substring(i, i + size));
            }
        }
        return new ArrayList<>(terms);
    }

    private String buildSnippet(String content, List<String> keywords) {
        String text = StringUtils.defaultString(content).replaceAll("\\s+", " ").trim();
        if (text.length() <= 220 || keywords.isEmpty()) {
            return StringUtils.abbreviate(text, 220);
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String keyword : keywords) {
            int index = lower.indexOf(keyword.toLowerCase(Locale.ROOT));
            if (index >= 0) {
                int start = Math.max(0, index - 60);
                int end = Math.min(text.length(), index + keyword.length() + 120);
                return StringUtils.abbreviate(text.substring(start, end), 220);
            }
        }
        return StringUtils.abbreviate(text, 220);
    }

    private String normalize(String text) {
        return StringUtils.defaultString(text)
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^\\u4e00-\\u9fa5a-z0-9]+", " ")
            .trim();
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record ScoreResult(Double score, List<String> matchedKeywords, String detail) {
    }
}
