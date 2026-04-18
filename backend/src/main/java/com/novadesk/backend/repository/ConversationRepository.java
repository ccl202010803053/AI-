package com.novadesk.backend.repository;

import com.novadesk.backend.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    List<Conversation> findByUserIdOrderByPinnedDescUpdatedAtDesc(Long userId);
}
