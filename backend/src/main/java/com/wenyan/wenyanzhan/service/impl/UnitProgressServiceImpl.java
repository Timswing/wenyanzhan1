package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.UnitProgress;
import com.wenyan.wenyanzhan.mapper.UnitProgressMapper;
import com.wenyan.wenyanzhan.service.UnitProgressService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class UnitProgressServiceImpl extends ServiceImpl<UnitProgressMapper, UnitProgress> implements UnitProgressService {

    @Override
    public UnitProgress getByUserAndUnit(Long userId, Long unitId) {
        return baseMapper.selectByUserAndUnit(userId, unitId);
    }

    @Override
    @Transactional
    public void upsert(Long userId, Long unitId, Long sessionId, BigDecimal score, boolean passed) {
        UnitProgress up = baseMapper.selectByUserAndUnit(userId, unitId);
        LocalDateTime now = LocalDateTime.now();
        if (up == null) {
            up = new UnitProgress();
            up.setUserId(userId);
            up.setUnitId(unitId);
            up.setLastSessionId(sessionId);
            up.setBestScore(score);
            up.setPassed(passed ? 1 : 0);
            up.setPassedAt(passed ? now : null);
            up.setUpdatedAt(now);
            baseMapper.insert(up);
            return;
        }
        if (score != null && (up.getBestScore() == null || score.compareTo(up.getBestScore()) > 0)) {
            up.setBestScore(score);
        }
        up.setLastSessionId(sessionId);
        if (passed) {
            up.setPassed(1);
            if (up.getPassedAt() == null) {
                up.setPassedAt(now);
            }
        }
        up.setUpdatedAt(now);
        baseMapper.updateById(up);
    }
}