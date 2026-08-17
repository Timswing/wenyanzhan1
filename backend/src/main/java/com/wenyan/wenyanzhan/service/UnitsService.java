package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.Units;

import java.util.List;

public interface UnitsService extends IService<Units> {

    /**
     * 根据条件分页查询单元
     *
     * @param page    分页对象
     * @param status  状态筛选
     * @param keyword 关键词筛选
     * @return 分页结果
     */
    IPage<Units> selectPageWithCondition(Page<Units> page, Integer status, String keyword);

    /**
     * 根据ID集合批量查询单元
     *
     * @param ids 单元ID集合
     * @return 单元列表
     */
    List<Units> selectByIds(List<Long> ids);

    /**
     * 根据状态查询单元列表
     *
     * @param status 状态
     * @return 单元列表
     */
    List<Units> selectByStatus(Integer status);

    /**
     * 按排序序号查询单元列表
     *
     * @return 单元列表
     */
    List<Units> selectAllOrderBySequence();

    /**
     * 根据状态统计单元数量
     *
     * @param status 状态
     * @return 数量
     */
    int countByStatus(Integer status);

    /**
     * 根据ID软删除单元
     *
     * @param id 单元ID
     * @return 受影响行数
     */
    int softDeleteById(Long id);
}
