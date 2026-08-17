package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.WordMeanings;

import java.util.List;

public interface WordMeaningsService extends IService<WordMeanings> {

    /**
     * 根据条件分页查询词条义项
     *
     * @param page        分页对象
     * @param wordId      词条ID筛选
     * @param meaningTag  义项标签筛选
     * @return 分页结果
     */
    IPage<WordMeanings> selectPageWithCondition(Page<WordMeanings> page, Long wordId, String meaningTag);

    /**
     * 根据ID集合批量查询义项
     *
     * @param ids 义项ID集合
     * @return 义项列表
     */
    List<WordMeanings> selectByIds(List<Long> ids);

    /**
     * 根据词条ID查询义项列表
     *
     * @param wordId 词条ID
     * @return 义项列表
     */
    List<WordMeanings> selectByWordId(Long wordId);

    /**
     * 根据词条ID删除全部义项（重建义项时用）
     *
     * @param wordId 词条ID
     * @return 受影响行数
     */
    int deleteByWordId(Long wordId);

    /**
     * 根据词条ID统计义项数量
     *
     * @param wordId 词条ID
     * @return 数量
     */
    int countByWordId(Long wordId);

    int insertBatch(List<WordMeanings> list);
}
