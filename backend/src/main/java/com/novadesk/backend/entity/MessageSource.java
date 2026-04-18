package com.novadesk.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "message_source")
public class MessageSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "message_id", nullable = false)
    private Long messageId;

    @Column(name = "document_id", nullable = false)
    private Long documentId;

    @Column(name = "chunk_id", nullable = false)
    private Long chunkId;

    @Column(nullable = false)
    private Double score;

    @Column(length = 1000)
    private String snippet;

    @Column(name = "matched_keywords", length = 500)
    private String matchedKeywords;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
