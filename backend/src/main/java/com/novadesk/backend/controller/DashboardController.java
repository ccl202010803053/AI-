package com.novadesk.backend.controller;

import com.novadesk.backend.common.ApiResponse;
import com.novadesk.backend.security.SecurityUtils;
import com.novadesk.backend.service.DashboardService;
import com.novadesk.backend.vo.AnnouncementVo;
import com.novadesk.backend.vo.DashboardOverviewVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewVo> overview() {
        return ApiResponse.success(dashboardService.getOverview(SecurityUtils.getLoginUser().getUserId()));
    }

    @GetMapping("/announcements")
    public ApiResponse<List<AnnouncementVo>> announcements() {
        return ApiResponse.success(dashboardService.getAnnouncements());
    }
}
