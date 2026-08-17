package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.Words;
import com.wenyan.wenyanzhan.mapper.WordsMapper;
import com.wenyan.wenyanzhan.service.WordsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WordsServiceImpl extends ServiceImpl<WordsMapper, Words> implements WordsService {

    @Override
    public IPage<Words> selectPageWithCondition(Page<Words> page, Integer wordType, Long unitId, Integer status, String keyword) {
        return baseMapper.selectPageWithCondition(page, wordType, unitId, status, keyword);
    }

    @Override
    public List<Words> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<Words> selectByWordType(Integer wordType) {
        return baseMapper.selectByWordType(wordType);
    }

    @Override
    public List<Words> selectByUnitId(Long unitId) {
        return baseMapper.selectByUnitId(unitId);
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
