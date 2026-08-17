package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.Questions;

import java.util.List;

public interface QuestionsService extends IService<Questions> {

    /**
     * 根据题库ID、单元ID、题型、难度、状态分页查询题目
     *
     * @param page         分页对象
     * @param bankId       题库ID
     * @param unitId       单元ID
     * @param questionType 题型
     * @param difficulty   难度
     * @param status       状态
     * @return 分页结果
     */
    IPage<Questions> selectPageWithCondition(Page<Questions> page, Long bankId, Long unitId, String questionType, Integer difficulty, Integer status);

    /**
     * 根据ID集合批量查询题目
     *
     * @param ids ID集合
     * @return 题目列表
     */
    List<Questions> selectByIds(List<Long> ids);

    /**
     * 根据题库ID查询题目
     *
     * @param bankId 题库ID
     * @return 题目列表
     */
    List<Questions> selectByBankId(Long bankId);

    /**
     * 根据题型查询题目
     *
     * @param questionType 题型
     * @return 题目列表
     */
    List<Questions> selectByQuestionType(String questionType);

    /**
     * 根据题库ID查询题目并按难度排序
     *
     * @param bankId 题库ID
     * @return 题目列表
     */
    List<Questions> selectByBankIdOrderByDifficulty(Long bankId);

    /**
     * 根据知识点ID查询题目
     *
     * @param knowledgePointId 知识点ID
     * @return 题目列表
     */
    List<Questions> selectByKnowledgePointId(Long knowledgePointId);

    /**
     * 根据单元ID查询题目
     *
     * @param unitId 单元ID
     * @return 题目列表
     */
    List<Questions> selectByUnitId(Long unitId);

    /**
     * 根据题库ID统计题目数量
     *
     * @param bankId 题库ID
     * @return 题目数量
     */
    int countByBankId(Long bankId);

    /**
     * 删除题库下全部题目（删除题库前清理用）
     *
     * @param bankId 题库ID
     * @return 影响行数
     */
    int deleteByBankId(Long bankId);

    /**
     * 根据ID软删除题目
     *
     * @param id 题目ID
     * @return 影响行数
     */
    int softDeleteById(Long id);

    /**
     * 根据ID集合批量软删除题目
     *
     * @param ids ID集合
     * @return 影响行数
     */
    int softDeleteByIds(List<Long> ids);

    int insertBatch(List<Questions> list);
}
