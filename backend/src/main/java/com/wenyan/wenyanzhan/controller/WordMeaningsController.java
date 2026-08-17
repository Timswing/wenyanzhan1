package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.WordMeanings;
import com.wenyan.wenyanzhan.service.WordMeaningsService;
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
 * 词条义项控制器
 */
@RestController
@RequestMapping("/api/word-meanings")
@RequiredArgsConstructor
public class WordMeaningsController {

    private final WordMeaningsService wordMeaningsService;

    /**
     * 分页查询义项
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<WordMeanings>> page(BaseRequest request, Long wordId, String meaningTag) {
        Page<WordMeanings> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<WordMeanings> result = wordMeaningsService.selectPageWithCondition(page, wordId, meaningTag);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    /**
     * 根据ID查询义项
     */
    @GetMapping("/{id}")
    public ApiResponse<WordMeanings> getById(@PathVariable Long id) {
        return ApiResponse.success(wordMeaningsService.getById(id));
    }

    /**
     * 根据词条查询义项列表
     */
    @GetMapping("/word/{wordId}")
    public ApiResponse<List<WordMeanings>> selectByWordId(@PathVariable Long wordId) {
        return ApiResponse.success(wordMeaningsService.selectByWordId(wordId));
    }

    /**
     * 统计词条义项数
     */
    @GetMapping("/count/word/{wordId}")
    public ApiResponse<Integer> countByWordId(@PathVariable Long wordId) {
        return ApiResponse.success(wordMeaningsService.countByWordId(wordId));
    }

    /**
     * 新增义项
     */
    @PostMapping
    public ApiResponse<Void> save(@RequestBody WordMeanings entity) {
        wordMeaningsService.save(entity);
        return ApiResponse.success();
    }

    /**
     * 更新义项
     */
    @PutMapping
    public ApiResponse<Void> update(@RequestBody WordMeanings entity) {
        wordMeaningsService.updateById(entity);
        return ApiResponse.success();
    }

    /**
     * 删除义项
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        wordMeaningsService.removeById(id);
        return ApiResponse.success();
    }
}
