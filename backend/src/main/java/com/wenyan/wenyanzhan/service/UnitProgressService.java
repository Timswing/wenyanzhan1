package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.UnitProgress;

import java.math.BigDecimal;

/**
 * 单元闯关通过状态。
 */
public interface UnitProgressService extends IService<UnitProgress> {

    UnitProgress getByUserAndUnit(Long userId, Long unitId);

    /**
     * upsert 单元进度：best_score 取历史最大值，通过则置 passed=1。
     */
    void upsert(Long userId, Long unitId, Long sessionId, BigDecimal score, boolean passed);
}