package com.novadesk.backend.service.impl;

import com.novadesk.backend.config.AppProperties;
import com.novadesk.backend.entity.DocumentChunk;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DocumentProcessingSupportTest {

    @Test
    void shouldInferDocumentTypeFromExtension() {
        AppProperties properties = new AppProperties();
        DocumentProcessingSupport support = new DocumentProcessingSupport(properties);

        assertEquals("PDF", support.inferType("guide.pdf"));
        assertEquals("DOCX", support.inferType("guide.docx"));
        assertEquals("MD", support.inferType("guide.md"));
        assertEquals("TXT", support.inferType("guide.unknown"));
    }

    @Test
    void shouldSplitChunksWithOverlap() {
        AppProperties properties = new AppProperties();
        properties.getRetrieval().setChunkSize(60);
        properties.getRetrieval().setChunkOverlap(12);
        DocumentProcessingSupport support = new DocumentProcessingSupport(properties);

        String content = """
            Vue is a progressive JavaScript framework for building user interfaces.

            Pinia is a state management solution that works naturally with Vue 3.

            Knowledge base search should keep chunk overlap to preserve context.
            """;

        List<DocumentChunk> chunks = support.splitChunks(1L, content);

        assertTrue(chunks.size() >= 2);
        assertTrue(chunks.get(0).getContent().length() > 0);
        assertTrue(chunks.get(1).getContent().length() > 0);
    }
}
