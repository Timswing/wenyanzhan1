package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.QuestionBanks;
import com.wenyan.wenyanzhan.mapper.QuestionBanksMapper;
import com.wenyan.wenyanzhan.service.QuestionBanksService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class QuestionBanksServiceImpl extends ServiceImpl<QuestionBanksMapper, QuestionBanks> implements QuestionBanksService {

    @Override
    public IPage<QuestionBanks> selectPageWithCondition(Page<QuestionBanks> page, Integer bankType, Long unitId, Integer status) {
        return baseMapper.selectPageWithCondition(page, bankType, unitId, status);
    }

    @Override
    public List<QuestionBanks> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<QuestionBanks> selectByUnitId(Long unitId) {
        return baseMapper.selectByUnitId(unitId);
    }

    @Override
    public List<QuestionBanks> selectByBankType(Integer bankType) {
        return baseMapper.selectByBankType(bankType);
    }

    @Override
    public int countByUnitId(Long unitId) {
        return baseMapper.countByUnitId(unitId);
    }

    @Override
    public int softDeleteById(Long id) {
        return baseMapper.softDeleteById(id);
    }

    @Override
    public int softDeleteByIds(List<Long> ids) {
        return baseMapper.softDeleteByIds(ids);
    }
}
