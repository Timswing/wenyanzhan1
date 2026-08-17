package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.PracticeSessions;

import java.util.List;

public interface PracticeSessionsService extends IService<PracticeSessions> {

    /**
     * 条件分页查询练习会话
     */
    IPage<PracticeSessions> selectPageWithCondition(Page<PracticeSessions> page, Long userId, Long bankId, Integer mode, Integer status);

    /**
     * 根据ID列表批量查询练习会话
     */
    List<PracticeSessions> selectByIds(List<Long> ids);

    /**
     * 根据用户ID查询练习会话
     */
    List<PracticeSessions> selectByUserId(Long userId);

    /**
     * 根据题库ID查询练习会话
     */
    List<PracticeSessions> selectByBankId(Long bankId);

    /**
     * 更新会话状态（交卷）
     */
    int updateStatusById(Long id, Integer status);

    /**
     * 根据用户ID和状态统计练习会话数量
     */
    int countByUserIdAndStatus(Long userId, Integer status);

    /**
     * 根据用户ID软删除全部练习会话（status=2，用户注销时用）
     */
    int softDeleteByUserId(Long userId);

    /**
     * 根据ID软删除练习会话（status=2）
     */
    int softDeleteById(Long id);

    /**
     * 批量插入练习会话
     */
    int insertBatch(List<PracticeSessions> list);
}
