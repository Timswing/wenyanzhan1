package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.WordMeanings;
import com.wenyan.wenyanzhan.mapper.WordMeaningsMapper;
import com.wenyan.wenyanzhan.service.WordMeaningsService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WordMeaningsServiceImpl extends ServiceImpl<WordMeaningsMapper, WordMeanings> implements WordMeaningsService {

    @Override
    public IPage<WordMeanings> selectPageWithCondition(Page<WordMeanings> page, Long wordId, String meaningTag) {
        return baseMapper.selectPageWithCondition(page, wordId, meaningTag);
    }

    @Override
    public List<WordMeanings> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<WordMeanings> selectByWordId(Long wordId) {
        return baseMapper.selectByWordId(wordId);
    }

    @Override
    public int deleteByWordId(Long wordId) {
        return baseMapper.deleteByWordId(wordId);
    }

    @Override
    public int countByWordId(Long wordId) {
        return baseMapper.countByWordId(wordId);
    }

    @Override
    public int insertBatch(List<WordMeanings> list) {
        return baseMapper.insertBatch(list);
    }
}
