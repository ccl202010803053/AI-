package com.novadesk.backend.repository;

import com.novadesk.backend.entity.RecommendedQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecommendedQuestionRepository extends JpaRepository<RecommendedQuestion, Long> {

    List<RecommendedQuestion> findAllByOrderBySortOrderAscIdAsc();
}
