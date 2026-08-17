package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.Articles;
import com.wenyan.wenyanzhan.mapper.ArticlesMapper;
import com.wenyan.wenyanzhan.service.ArticlesService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ArticlesServiceImpl extends ServiceImpl<ArticlesMapper, Articles> implements ArticlesService {

    @Override
    public IPage<Articles> selectPageWithCondition(Page<Articles> page, String author, String dynasty, Integer status, String keyword) {
        return baseMapper.selectPageWithCondition(page, author, dynasty, status, keyword);
    }

    @Override
    public List<Articles> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<Articles> selectByAuthor(String author) {
        return baseMapper.selectByAuthor(author);
    }

    @Override
    public List<Articles> selectByDynasty(String dynasty) {
        return baseMapper.selectByDynasty(dynasty);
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
