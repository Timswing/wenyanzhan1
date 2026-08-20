package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.response.DashboardSummary;

public interface DashboardService {

    DashboardSummary getDashboard(Long userId);
}
