package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.PageQuery;
import com.wenyan.wenyanzhan.dto.response.ArticleDetailDTO;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.ArticleSentences;
import com.wenyan.wenyanzhan.entity.Articles;
import com.wenyan.wenyanzhan.service.ArticleSentencesService;
import com.wenyan.wenyanzhan.service.ArticlesService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 篇目控制器
 * 前端：GET /articles, GET /articles/{id}/view
 */
@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticlesController {

    private final ArticlesService articlesService;
    private final ArticleSentencesService articleSentencesService;

    /**
     * 分页查询篇目列表
     * 前端：GET /articles?page=&page_size=&keyword=
     */
    @GetMapping
    public ApiResponse<PageResult<Articles>> page(
            PageQuery query,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String dynasty,
            @RequestParam(required = false) Integer status) {
        Page<Articles> p = new Page<>(query.getPage(), query.getPageSize());
        IPage<Articles> r = articlesService.selectPageWithCondition(p, author, dynasty, status, query.getKeyword());
        return ApiResponse.success(PageResult.fromPage(r));
    }

    /**
     * 篇目详情（嵌套段落 + 句子）
     * 前端：GET /articles/{id}/view
     */
    @GetMapping("/{id}/view")
    public ApiResponse<ArticleDetailDTO> getDetail(@PathVariable Long id) {
        Articles a = articlesService.getById(id);
        if (a == null) return ApiResponse.success(null);

        ArticleDetailDTO dto = new ArticleDetailDTO();
        dto.setId(a.getId());
        dto.setTitle(a.getTitle());
        dto.setAuthor(a.getAuthor());
        dto.setDynasty(a.getDynasty());
        dto.setSource(a.getSource());
        dto.setIntroduction(a.getIntroduction());
        dto.setPublishedStatus(a.getPublishedStatus());

        List<ArticleSentences> allSentences = articleSentencesService.selectByArticleId(id);
        ArticleDetailDTO.SectionVO virtualSection = ArticleDetailDTO.wrapSection(allSentences);
        dto.setSections(new ArrayList<>(List.of(virtualSection)));
        return ApiResponse.success(dto);
    }

    /* ---------- 原方法保留，路径兼容 ---------- */
    @Deprecated
    @GetMapping("/page")
    public ApiResponse<PageResult<Articles>> pageOld(
            PageQuery query, String author, String dynasty, Integer status, String keyword) {
        return page(query, author, dynasty, status);
    }

    @Deprecated
    @GetMapping("/{id}")
    public ApiResponse<Articles> getByIdOld(@PathVariable Long id) {
        return ApiResponse.success(articlesService.getById(id));
    }

    @GetMapping("/author/{author}")
    public ApiResponse<List<Articles>> listByAuthor(@PathVariable String author) {
        return ApiResponse.success(articlesService.selectByAuthor(author));
    }

    @GetMapping("/dynasty/{dynasty}")
    public ApiResponse<List<Articles>> listByDynasty(@PathVariable String dynasty) {
        return ApiResponse.success(articlesService.selectByDynasty(dynasty));
    }

    @PostMapping
    public ApiResponse<Void> save(@RequestBody Articles entity) {
        articlesService.save(entity);
        return ApiResponse.success();
    }

    @PutMapping
    public ApiResponse<Void> update(@RequestBody Articles entity) {
        articlesService.updateById(entity);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        articlesService.softDeleteById(id);
        return ApiResponse.success();
    }
}
