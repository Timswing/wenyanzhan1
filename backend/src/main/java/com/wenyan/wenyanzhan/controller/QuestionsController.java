package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.Questions;
import com.wenyan.wenyanzhan.service.QuestionsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 题目控制器
 */
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionsController {

    private final QuestionsService questionsService;

    /**
     * 分页查询题目
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<Questions>> page(BaseRequest request,
                                              Long bankId,
                                              Long unitId,
                                              String questionType,
                                              Integer difficulty,
                                              Integer status) {
        Page<Questions> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<Questions> result = questionsService.selectPageWithCondition(page, bankId, unitId, questionType, difficulty, status);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    /**
     * 根据ID查询题目
     */
    @GetMapping("/{id}")
    public ApiResponse<Questions> getById(@PathVariable Long id) {
        return ApiResponse.success(questionsService.getById(id));
    }

    /**
     * 根据题库查询题目
     */
    @GetMapping("/bank/{bankId}")
    public ApiResponse<List<Questions>> listByBankId(@PathVariable Long bankId) {
        return ApiResponse.success(questionsService.selectByBankId(bankId));
    }

    /**
     * 根据单元查询题目
     */
    @GetMapping("/unit/{unitId}")
    public ApiResponse<List<Questions>> listByUnitId(@PathVariable Long unitId) {
        return ApiResponse.success(questionsService.selectByUnitId(unitId));
    }

    /**
     * 根据题型查询题目
     */
    @GetMapping("/type/{questionType}")
    public ApiResponse<List<Questions>> listByQuestionType(@PathVariable String questionType) {
        return ApiResponse.success(questionsService.selectByQuestionType(questionType));
    }

    /**
     * 统计题库题目数
     */
    @GetMapping("/count/bank/{bankId}")
    public ApiResponse<Integer> countByBankId(@PathVariable Long bankId) {
        return ApiResponse.success(questionsService.countByBankId(bankId));
    }

    /**
     * 新增题目
     */
    @PostMapping
    public ApiResponse<Void> save(@RequestBody Questions entity) {
        questionsService.save(entity);
        return ApiResponse.success();
    }

    /**
     * 更新题目
     */
    @PutMapping
    public ApiResponse<Void> update(@RequestBody Questions entity) {
        questionsService.updateById(entity);
        return ApiResponse.success();
    }

    /**
     * 软删除题目
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        questionsService.softDeleteById(id);
        return ApiResponse.success();
    }
}
