package com.novadesk.backend.repository;

import com.novadesk.backend.entity.MessageSource;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MessageSourceRepository extends JpaRepository<MessageSource, Long> {

    List<MessageSource> findByMessageIdOrderByScoreDesc(Long messageId);

    @Modifying
    void deleteByMessageIdIn(List<Long> messageIds);

    @Modifying
    void deleteByDocumentId(Long documentId);
}
