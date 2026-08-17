package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.QuestionBanks;

import java.util.List;

public interface QuestionBanksService extends IService<QuestionBanks> {

    /**
     * 根据题库类型、单元ID、状态分页查询题库
     *
     * @param page     分页对象
     * @param bankType 题库类型
     * @param unitId   单元ID
     * @param status   状态
     * @return 分页结果
     */
    IPage<QuestionBanks> selectPageWithCondition(Page<QuestionBanks> page, Integer bankType, Long unitId, Integer status);

    /**
     * 根据ID集合批量查询题库
     *
     * @param ids ID集合
     * @return 题库列表
     */
    List<QuestionBanks> selectByIds(List<Long> ids);

    /**
     * 根据单元ID查询题库
     *
     * @param unitId 单元ID
     * @return 题库列表
     */
    List<QuestionBanks> selectByUnitId(Long unitId);

    /**
     * 根据题库类型查询题库
     *
     * @param bankType 题库类型
     * @return 题库列表
     */
    List<QuestionBanks> selectByBankType(Integer bankType);

    /**
     * 根据单元ID统计题库数量
     *
     * @param unitId 单元ID
     * @return 题库数量
     */
    int countByUnitId(Long unitId);

    /**
     * 根据ID软删除题库
     *
     * @param id 题库ID
     * @return 影响行数
     */
    int softDeleteById(Long id);

    /**
     * 根据ID集合批量软删除题库
     *
     * @param ids ID集合
     * @return 影响行数
     */
    int softDeleteByIds(List<Long> ids);
}
