package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.ArticleSentences;
import com.wenyan.wenyanzhan.mapper.ArticleSentencesMapper;
import com.wenyan.wenyanzhan.service.ArticleSentencesService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ArticleSentencesServiceImpl extends ServiceImpl<ArticleSentencesMapper, ArticleSentences> implements ArticleSentencesService {

    @Override
    public IPage<ArticleSentences> selectPageWithCondition(Page<ArticleSentences> page, Long articleId, Long sectionId) {
        return baseMapper.selectPageWithCondition(page, articleId, sectionId);
    }

    @Override
    public List<ArticleSentences> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<ArticleSentences> selectByArticleId(Long articleId) {
        return baseMapper.selectByArticleId(articleId);
    }

    @Override
    public List<ArticleSentences> selectBySectionId(Long sectionId) {
        return baseMapper.selectBySectionId(sectionId);
    }

    @Override
    public int deleteByArticleId(Long articleId) {
        return baseMapper.deleteByArticleId(articleId);
    }

    @Override
    public int deleteBySectionId(Long sectionId) {
        return baseMapper.deleteBySectionId(sectionId);
    }

    @Override
    public int countByArticleId(Long articleId) {
        return baseMapper.countByArticleId(articleId);
    }

    @Override
    public int insertBatch(List<ArticleSentences> list) {
        return baseMapper.insertBatch(list);
    }
}
