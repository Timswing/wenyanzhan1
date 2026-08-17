package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.Units;
import com.wenyan.wenyanzhan.mapper.UnitsMapper;
import com.wenyan.wenyanzhan.service.UnitsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UnitsServiceImpl extends ServiceImpl<UnitsMapper, Units> implements UnitsService {

    @Override
    public IPage<Units> selectPageWithCondition(Page<Units> page, Integer status, String keyword) {
        return baseMapper.selectPageWithCondition(page, status, keyword);
    }

    @Override
    public List<Units> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<Units> selectByStatus(Integer status) {
        return baseMapper.selectByStatus(status);
    }

    @Override
    public List<Units> selectAllOrderBySequence() {
        return baseMapper.selectAllOrderBySequence();
    }

    @Override
    public int countByStatus(Integer status) {
        return baseMapper.countByStatus(status);
    }

    @Override
    public int softDeleteById(Long id) {
        return baseMapper.softDeleteById(id);
    }
}
