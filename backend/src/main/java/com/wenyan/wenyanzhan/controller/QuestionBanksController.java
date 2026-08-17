package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.QuestionBanks;
import com.wenyan.wenyanzhan.service.QuestionBanksService;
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
 * 题库控制器
 */
@RestController
@RequestMapping("/api/question-banks")
@RequiredArgsConstructor
public class QuestionBanksController {

    private final QuestionBanksService questionBanksService;

    /**
     * 分页查询题库
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<QuestionBanks>> page(BaseRequest request,
                                                  Integer bankType,
                                                  Long unitId,
                                                  Integer status) {
        Page<QuestionBanks> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<QuestionBanks> result = questionBanksService.selectPageWithCondition(page, bankType, unitId, status);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    /**
     * 根据ID查询题库
     */
    @GetMapping("/{id}")
    public ApiResponse<QuestionBanks> getById(@PathVariable Long id) {
        return ApiResponse.success(questionBanksService.getById(id));
    }

    /**
     * 根据单元查询题库
     */
    @GetMapping("/unit/{unitId}")
    public ApiResponse<List<QuestionBanks>> listByUnitId(@PathVariable Long unitId) {
        return ApiResponse.success(questionBanksService.selectByUnitId(unitId));
    }

    /**
     * 根据类型查询题库
     */
    @GetMapping("/type/{bankType}")
    public ApiResponse<List<QuestionBanks>> listByBankType(@PathVariable Integer bankType) {
        return ApiResponse.success(questionBanksService.selectByBankType(bankType));
    }

    /**
     * 新增题库
     */
    @PostMapping
    public ApiResponse<Void> save(@RequestBody QuestionBanks entity) {
        questionBanksService.save(entity);
        return ApiResponse.success();
    }

    /**
     * 更新题库
     */
    @PutMapping
    public ApiResponse<Void> update(@RequestBody QuestionBanks entity) {
        questionBanksService.updateById(entity);
        return ApiResponse.success();
    }

    /**
     * 软删除题库
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        questionBanksService.softDeleteById(id);
        return ApiResponse.success();
    }
}
