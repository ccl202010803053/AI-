package com.novadesk.backend.repository;

import com.novadesk.backend.entity.Message;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    long countByConversationId(Long conversationId);

    @Query("select m from Message m where m.id = :messageId and m.conversationId = :conversationId")
    Optional<Message> findByIdAndConversationId(@Param("messageId") Long messageId, @Param("conversationId") Long conversationId);

    List<Message> findByConversationId(Long conversationId);

    @Modifying
    void deleteByConversationId(Long conversationId);
}
