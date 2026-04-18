package com.novadesk.backend.service.impl;

import com.novadesk.backend.entity.Announcement;
import com.novadesk.backend.entity.Conversation;
import com.novadesk.backend.entity.Document;
import com.novadesk.backend.entity.Message;
import com.novadesk.backend.repository.AnnouncementRepository;
import com.novadesk.backend.repository.ConversationRepository;
import com.novadesk.backend.repository.DocumentRepository;
import com.novadesk.backend.repository.MessageRepository;
import com.novadesk.backend.service.DashboardService;
import com.novadesk.backend.vo.AnnouncementVo;
import com.novadesk.backend.vo.DashboardOverviewVo;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final DocumentRepository documentRepository;
    private final AnnouncementRepository announcementRepository;

    public DashboardServiceImpl(ConversationRepository conversationRepository, MessageRepository messageRepository,
                                DocumentRepository documentRepository, AnnouncementRepository announcementRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.documentRepository = documentRepository;
        this.announcementRepository = announcementRepository;
    }

    @Override
    public DashboardOverviewVo getOverview(Long userId) {
        List<Conversation> conversations = conversationRepository.findByUserIdOrderByPinnedDescUpdatedAtDesc(userId);
        List<Message> messages = conversations.stream()
            .flatMap(item -> messageRepository.findByConversationIdOrderByCreatedAtAsc(item.getId()).stream())
            .toList();
        List<Document> documents = documentRepository.findAll().stream()
            .filter(item -> item.getUserId().equals(userId))
            .toList();
        long todayQuestions = messages.stream()
            .filter(item -> "user".equals(item.getRole()) && item.getCreatedAt().toLocalDate().equals(LocalDate.now()))
            .count();
        long assistantCount = messages.stream().filter(item -> "assistant".equals(item.getRole())).count();
        long likedCount = messages.stream().filter(item -> "like".equals(item.getFeedback())).count();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalConversations", conversations.size());
        stats.put("todayQuestions", todayQuestions);
        stats.put("documentCount", documents.size());
        stats.put("responseTime", "1.6s");
        stats.put("hitRate", "88%");
        stats.put("satisfaction", assistantCount == 0 ? "0%" : Math.round(likedCount * 100.0 / assistantCount) + "%");

        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            long count = messages.stream()
                .filter(item -> "user".equals(item.getRole()) && item.getCreatedAt().toLocalDate().equals(day))
                .count();
            trend.add(Map.<String, Object>of("date", day.getMonthValue() + "-" + String.format("%02d", day.getDayOfMonth()), "value", count));
        }

        List<Map<String, Object>> categoryStats = documents.stream()
            .collect(Collectors.groupingBy(Document::getCategory, Collectors.counting()))
            .entrySet().stream()
            .map(entry -> Map.<String, Object>of("category", entry.getKey(), "count", entry.getValue()))
            .toList();

        List<Map<String, Object>> hotDocuments = documents.stream()
            .sorted(Comparator.comparing(Document::getHitCount, Comparator.nullsLast(Integer::compareTo)).reversed())
            .limit(5)
            .map(item -> Map.<String, Object>of("title", item.getName(), "count", item.getHitCount()))
            .toList();

        List<Map<String, Object>> hotQuestions = messages.stream()
            .filter(item -> "user".equals(item.getRole()))
            .collect(Collectors.groupingBy(Message::getContent, Collectors.counting()))
            .entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .limit(5)
            .map(entry -> Map.<String, Object>of("title", entry.getKey(), "count", entry.getValue()))
            .toList();

        return DashboardOverviewVo.builder()
            .stats(stats)
            .trend(trend)
            .categoryStats(categoryStats)
            .hotDocuments(hotDocuments)
            .hotQuestions(hotQuestions)
            .announcements(getAnnouncements())
            .build();
    }

    @Override
    public List<AnnouncementVo> getAnnouncements() {
        return announcementRepository.findTop10ByOrderByCreatedAtDesc().stream().map(this::toVo).toList();
    }

    private AnnouncementVo toVo(Announcement item) {
        return AnnouncementVo.builder()
            .id(item.getId())
            .title(item.getTitle())
            .content(item.getContent())
            .level(item.getLevel())
            .createdAt(item.getCreatedAt())
            .build();
    }
}
