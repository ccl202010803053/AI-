package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class DashboardOverviewVo {

    private Map<String, Object> stats;
    private List<Map<String, Object>> trend;
    private List<Map<String, Object>> categoryStats;
    private List<Map<String, Object>> hotDocuments;
    private List<Map<String, Object>> hotQuestions;
    private List<AnnouncementVo> announcements;
}
