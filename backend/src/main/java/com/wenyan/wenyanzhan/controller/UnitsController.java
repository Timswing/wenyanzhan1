package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.UnitProgress;
import com.wenyan.wenyanzhan.entity.Units;
import com.wenyan.wenyanzhan.service.UnitProgressService;
import com.wenyan.wenyanzhan.service.UnitsService;
import com.wenyan.wenyanzhan.service.WordsService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单元控制器
 * 前端：GET /units （axios baseURL=/api → /api/units）
 */
@RestController
@RequestMapping("/api/units")
@RequiredArgsConstructor
public class UnitsController {

    private final UnitsService unitsService;
    private final WordsService wordsService;
    private final UnitProgressService unitProgressService;

    /**
     * 查询全部单元（前端期望一次性拉全部，不分页）
     * 前端：GET /units
     */
    @GetMapping
    public ApiResponse<List<Units>> list() {
        List<Units> result = unitsService.selectAllOrderBySequence();
        if (result != null && !result.isEmpty()) {
            result.forEach(u -> u.setWordCount(wordsService.countByUnitId(u.getId())));
        }
        return ApiResponse.success(result);
    }

    /** （保留）分页查询，供后台管理使用 */
    @GetMapping("/page")
    @Deprecated
    public ApiResponse<PageResult<Units>> page(BaseRequest request, Integer status, String keyword) {
        Page<Units> p = new Page<>(request.getPage(), request.getPageSize());
        IPage<Units> r = unitsService.selectPageWithCondition(p, status, keyword);
        return ApiResponse.success(PageResult.fromPage(r));
    }

    @GetMapping("/{id}")
    public ApiResponse<Units> getById(@PathVariable Long id) {
        return ApiResponse.success(unitsService.getById(id));
    }

    /** 单元闯关进度（当前用户） */
    @GetMapping("/{id}/progress")
    public ApiResponse<Map<String, Object>> progress(@PathVariable Long id, HttpServletRequest httpRequest) {
        Long userId = resolveUserId(httpRequest);
        UnitProgress up = unitProgressService.getByUserAndUnit(userId, id);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("unit_id", id);
        m.put("passed", up != null && Integer.valueOf(1).equals(up.getPassed()));
        m.put("best_score", up == null ? null : up.getBestScore());
        m.put("passed_at", up == null ? null : up.getPassedAt());
        return ApiResponse.success(m);
    }

    /** （保留）原 /list 路径兼容，建议前端尽快切到根路径 */
    @GetMapping("/list")
    @Deprecated
    public ApiResponse<List<Units>> listOld() {
        return ApiResponse.success(unitsService.selectAllOrderBySequence());
    }

    @GetMapping("/status/{status}")
    public ApiResponse<List<Units>> selectByStatus(@PathVariable Integer status) {
        return ApiResponse.success(unitsService.selectByStatus(status));
    }

    @PostMapping
    public ApiResponse<Void> save(@RequestBody Units entity) {
        unitsService.save(entity);
        return ApiResponse.success();
    }

    @PutMapping
    public ApiResponse<Void> update(@RequestBody Units entity) {
        unitsService.updateById(entity);
        return ApiResponse.success();
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        unitsService.softDeleteById(id);
        return ApiResponse.success();
    }

    private Long resolveUserId(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        return userId == null ? 1L : userId;
    }
}
