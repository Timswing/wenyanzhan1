package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.ReviewTasks;

import java.time.LocalDateTime;
import java.util.List;

public interface ReviewTasksService extends IService<ReviewTasks> {

    /**
     * 条件分页查询复习任务
     */
    IPage<ReviewTasks> selectPageWithCondition(Page<ReviewTasks> page, Long userId, Integer status, String objectType);

    /**
     * 根据ID列表批量查询复习任务
     */
    List<ReviewTasks> selectByIds(List<Long> ids);

    /**
     * 根据用户ID查询复习任务
     */
    List<ReviewTasks> selectByUserId(Long userId);

    /**
     * 根据用户ID查询待办复习任务（按到期时间排序）
     */
    List<ReviewTasks> selectPendingByUserIdOrderByDueAt(Long userId);

    /**
     * 更新任务状态
     */
    int updateStatusById(Long id, Integer status);

    /**
     * 批量过期处理：due_at < 指定时间 且 status=0(待办) → status=2(过期)
     */
    int updateExpiredStatus(LocalDateTime beforeTime);

    /**
     * 根据用户ID和状态统计复习任务数量
     */
    int countByUserIdAndStatus(Long userId, Integer status);

    /**
     * 根据用户ID删除全部复习任务（用户注销时用）
     */
    int deleteByUserId(Long userId);

    /**
     * 根据ID软删除复习任务
     */
    int softDeleteById(Long id);
}
