package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.ArticleSentences;

import java.util.List;

public interface ArticleSentencesService extends IService<ArticleSentences> {

    /**
     * 根据篇目ID、段落ID分页查询句子
     *
     * @param page      分页对象
     * @param articleId 篇目ID
     * @param sectionId 段落ID
     * @return 分页结果
     */
    IPage<ArticleSentences> selectPageWithCondition(Page<ArticleSentences> page, Long articleId, Long sectionId);

    /**
     * 根据ID集合批量查询句子
     *
     * @param ids ID集合
     * @return 句子列表
     */
    List<ArticleSentences> selectByIds(List<Long> ids);

    /**
     * 根据篇目ID查询句子
     *
     * @param articleId 篇目ID
     * @return 句子列表
     */
    List<ArticleSentences> selectByArticleId(Long articleId);

    /**
     * 根据段落ID查询句子
     *
     * @param sectionId 段落ID
     * @return 句子列表
     */
    List<ArticleSentences> selectBySectionId(Long sectionId);

    /**
     * 根据篇目ID删除全部句子（重建句子时用）
     *
     * @param articleId 篇目ID
     * @return 影响行数
     */
    int deleteByArticleId(Long articleId);

    /**
     * 根据段落ID删除句子
     *
     * @param sectionId 段落ID
     * @return 影响行数
     */
    int deleteBySectionId(Long sectionId);

    /**
     * 根据篇目ID统计句子数量
     *
     * @param articleId 篇目ID
     * @return 句子数量
     */
    int countByArticleId(Long articleId);

    int insertBatch(List<ArticleSentences> list);
}
