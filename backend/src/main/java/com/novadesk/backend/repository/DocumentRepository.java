package com.novadesk.backend.repository;

import com.novadesk.backend.entity.Document;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long>, JpaSpecificationExecutor<Document> {

    Page<Document> findByUserId(Long userId, Pageable pageable);

    List<Document> findByUserId(Long userId);

    Optional<Document> findByUserIdAndContentHash(Long userId, String contentHash);
}
