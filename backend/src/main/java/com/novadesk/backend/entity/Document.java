package com.novadesk.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "document")
public class Document extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(length = 64)
    private String category;

    @Column(length = 32)
    private String type;

    @Column(length = 32)
    private String size;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(length = 500)
    private String description;

    @Column(name = "file_path", length = 500)
    private String filePath;

    @Column(name = "content_hash", length = 128)
    private String contentHash;

    @Lob
    @Column(name = "raw_content", columnDefinition = "LONGTEXT")
    private String rawContent;

    @Column(name = "parse_error", length = 1000)
    private String parseError;

    @Column(name = "chunk_count")
    private Integer chunkCount;

    @Column(name = "hit_count")
    private Integer hitCount;

    @Column(nullable = false)
    private Boolean enabled = true;
}
