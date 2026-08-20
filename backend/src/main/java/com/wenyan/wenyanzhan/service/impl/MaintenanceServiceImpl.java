package com.wenyan.wenyanzhan.service.impl;

import com.wenyan.wenyanzhan.mapper.MaintenanceMapper;
import com.wenyan.wenyanzhan.service.MaintenanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class MaintenanceServiceImpl implements MaintenanceService {

    private final MaintenanceMapper mapper;

    @Override
    @Transactional
    public int revokeExpiredReportShares() {
        return mapper.revokeExpiredReportShares(LocalDateTime.now(ZoneOffset.UTC));
    }
}
