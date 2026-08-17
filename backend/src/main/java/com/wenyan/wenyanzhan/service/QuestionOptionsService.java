package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.QuestionOptions;

import java.util.List;

public interface QuestionOptionsService extends IService<QuestionOptions> {

    /**
     * 根据题目ID、是否正确分页查询选项
     *
     * @param page       分页对象
     * @param questionId 题目ID
     * @param isCorrect  是否正确
     * @return 分页结果
     */
    IPage<QuestionOptions> selectPageWithCondition(Page<QuestionOptions> page, Long questionId, Integer isCorrect);

    /**
     * 根据ID集合批量查询选项
     *
     * @param ids ID集合
     * @return 选项列表
     */
    List<QuestionOptions> selectByIds(List<Long> ids);

    /**
     * 根据题目ID查询选项
     *
     * @param questionId 题目ID
     * @return 选项列表
     */
    List<QuestionOptions> selectByQuestionId(Long questionId);

    /**
     * 根据题目ID查询选项并按序号排序
     *
     * @param questionId 题目ID
     * @return 选项列表
     */
    List<QuestionOptions> selectByQuestionIdOrderBySequence(Long questionId);

    /**
     * 根据题目ID删除全部选项（重建选项时用）
     *
     * @param questionId 题目ID
     * @return 影响行数
     */
    int deleteByQuestionId(Long questionId);

    /**
     * 根据题目ID统计选项数量
     *
     * @param questionId 题目ID
     * @return 选项数量
     */
    int countByQuestionId(Long questionId);

    int insertBatch(List<QuestionOptions> list);
}
