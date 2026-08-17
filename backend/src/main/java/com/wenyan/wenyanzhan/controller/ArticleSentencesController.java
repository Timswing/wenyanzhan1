package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.ArticleSentences;
import com.wenyan.wenyanzhan.service.ArticleSentencesService;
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
 * 篇目句子控制器
 */
@RestController
@RequestMapping("/api/article-sentences")
@RequiredArgsConstructor
public class ArticleSentencesController {

    private final ArticleSentencesService articleSentencesService;

    /**
     * 分页查询句子
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<ArticleSentences>> page(BaseRequest request,
                                                     Long articleId,
                                                     Long sectionId) {
        Page<ArticleSentences> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<ArticleSentences> result = articleSentencesService.selectPageWithCondition(page, articleId, sectionId);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    /**
     * 根据ID查询句子
     */
    @GetMapping("/{id}")
    public ApiResponse<ArticleSentences> getById(@PathVariable Long id) {
        return ApiResponse.success(articleSentencesService.getById(id));
    }

    /**
     * 根据篇目查询句子
     */
    @GetMapping("/article/{articleId}")
    public ApiResponse<List<ArticleSentences>> listByArticleId(@PathVariable Long articleId) {
        return ApiResponse.success(articleSentencesService.selectByArticleId(articleId));
    }

    /**
     * 根据章节查询句子
     */
    @GetMapping("/section/{sectionId}")
    public ApiResponse<List<ArticleSentences>> listBySectionId(@PathVariable Long sectionId) {
        return ApiResponse.success(articleSentencesService.selectBySectionId(sectionId));
    }

    /**
     * 统计篇目句子数
     */
    @GetMapping("/count/article/{articleId}")
    public ApiResponse<Integer> countByArticleId(@PathVariable Long articleId) {
        return ApiResponse.success(articleSentencesService.countByArticleId(articleId));
    }

    /**
     * 新增句子
     */
    @PostMapping
    public ApiResponse<Void> save(@RequestBody ArticleSentences entity) {
        articleSentencesService.save(entity);
        return ApiResponse.success();
    }

    /**
     * 更新句子
     */
    @PutMapping
    public ApiResponse<Void> update(@RequestBody ArticleSentences entity) {
        articleSentencesService.updateById(entity);
        return ApiResponse.success();
    }

    /**
     * 删除句子
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        articleSentencesService.removeById(id);
        return ApiResponse.success();
    }
}
