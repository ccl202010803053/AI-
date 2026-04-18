package com.novadesk.backend.service;

import com.novadesk.backend.vo.AnnouncementVo;
import com.novadesk.backend.vo.DashboardOverviewVo;

import java.util.List;

public interface DashboardService {

    DashboardOverviewVo getOverview(Long userId);

    List<AnnouncementVo> getAnnouncements();
}
