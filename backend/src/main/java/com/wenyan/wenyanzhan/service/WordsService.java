package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.Words;

import java.util.List;

public interface WordsService extends IService<Words> {

    /**
     * 根据条件分页查询词条
     *
     * @param page     分页对象
     * @param wordType 词性筛选
     * @param unitId   单元ID筛选
     * @param status   状态筛选
     * @param keyword  关键词筛选
     * @return 分页结果
     */
    IPage<Words> selectPageWithCondition(Page<Words> page, Integer wordType, Long unitId, Integer status, String keyword);

    /**
     * 根据ID集合批量查询词条
     *
     * @param ids 词条ID集合
     * @return 词条列表
     */
    List<Words> selectByIds(List<Long> ids);

    /**
     * 根据词性查询词条列表
     *
     * @param wordType 词性
     * @return 词条列表
     */
    List<Words> selectByWordType(Integer wordType);

    /**
     * 根据单元ID查询词条列表
     *
     * @param unitId 单元ID
     * @return 词条列表
     */
    List<Words> selectByUnitId(Long unitId);

    /**
     * 统计单元下词条数
     *
     * @param unitId 单元ID
     * @return 数量
     */
    int countByUnitId(Long unitId);

    /**
     * 根据ID软删除词条
     *
     * @param id 词条ID
     * @return 受影响行数
     */
    int softDeleteById(Long id);

    /**
     * 根据ID集合批量软删除词条
     *
     * @param ids 词条ID集合
     * @return 受影响行数
     */
    int softDeleteByIds(List<Long> ids);
}
