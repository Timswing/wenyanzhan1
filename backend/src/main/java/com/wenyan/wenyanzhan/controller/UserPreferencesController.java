package com.wenyan.wenyanzhan.controller;

import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.entity.UserPreferences;
import com.wenyan.wenyanzhan.service.UserPreferencesService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 用户偏好控制器
 * 前端：GET /me/preferences, PUT /me/preferences
 * 语义化值：font_size xs/sm/md/lg/xl, theme light/dark
 */
@Slf4j
@RestController
@RequestMapping("/api/me/preferences")
@RequiredArgsConstructor
public class UserPreferencesController {

    private final UserPreferencesService userPreferencesService;

    /* ---------- 映射表 ---------- */
    private static final Map<Integer, String> FONT_SIZE_INT2STR = Map.of(
            1, "xs", 2, "sm", 3, "md", 4, "lg", 5, "xl"
    );
    private static final Map<String, Integer> FONT_SIZE_STR2INT;
    static {
        FONT_SIZE_STR2INT = new HashMap<>();
        FONT_SIZE_INT2STR.forEach((k, v) -> FONT_SIZE_STR2INT.put(v, k));
    }
    private static final Map<Integer, String> THEME_INT2STR = Map.of(
            1, "light", 2, "dark"
    );
    private static final Map<String, Integer> THEME_STR2INT;
    static {
        THEME_STR2INT = new HashMap<>();
        THEME_INT2STR.forEach((k, v) -> THEME_STR2INT.put(v, k));
    }

    private int intFromBool(Integer b) { return (b != null && b == 1) ? 1 : 0; }

    /**
     * GET /me/preferences — 把 Integer 字段转成语义化字符串返回
     */
    @GetMapping
    public ApiResponse<Map<String, Object>> get(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        UserPreferences p = userPreferencesService.selectByUserId(userId);

        Map<String, Object> resp = new HashMap<>();
        resp.put("font_size", p != null && p.getFontSize() != null
                ? FONT_SIZE_INT2STR.getOrDefault(p.getFontSize(), "md") : "md");
        resp.put("theme", p != null && p.getTheme() != null
                ? THEME_INT2STR.getOrDefault(p.getTheme(), "light") : "light");
        resp.put("night_mode", p != null && intFromBool(p.getNightMode()) == 1);
        resp.put("follow_system", p != null && intFromBool(p.getFollowSystem()) == 1);

        return ApiResponse.success(resp);
    }

    /**
     * PUT /me/preferences — 把语义化值转回 Integer 存库
     */
    @PutMapping
    public ApiResponse<Void> update(@RequestBody Map<String, Object> body, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        UserPreferences existing = userPreferencesService.selectByUserId(userId);
        UserPreferences p = existing != null ? existing : new UserPreferences();
        p.setUserId(userId);

        Object fs = body.get("font_size");
        if (fs instanceof String s) p.setFontSize(FONT_SIZE_STR2INT.getOrDefault(s, 3));

        Object th = body.get("theme");
        if (th instanceof String s) p.setTheme(THEME_STR2INT.getOrDefault(s, 1));

        Object nm = body.get("night_mode");
        if (nm instanceof Boolean b) p.setNightMode(b ? 1 : 0);
        else if (nm instanceof Number n) p.setNightMode(n.intValue() == 0 ? 0 : 1);

        Object fsys = body.get("follow_system");
        if (fsys instanceof Boolean b) p.setFollowSystem(b ? 1 : 0);
        else if (fsys instanceof Number n) p.setFollowSystem(n.intValue() == 0 ? 0 : 1);

        p.setUpdatedAt(java.time.LocalDateTime.now());

        if (existing == null) userPreferencesService.save(p);
        else userPreferencesService.updateById(p);

        return ApiResponse.success(null, "偏好已保存");
    }

    /* ---------- 旧路径兼容 ---------- */
    @Deprecated
    @PostMapping
    public ApiResponse<Void> saveOld(@RequestBody UserPreferences preferences, HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        preferences.setUserId(userId);
        UserPreferences existing = userPreferencesService.selectByUserId(userId);
        if (existing != null) {
            preferences.setId(existing.getId());
            userPreferencesService.updateById(preferences);
        } else {
            userPreferencesService.save(preferences);
        }
        return ApiResponse.success();
    }

    @DeleteMapping
    public ApiResponse<Void> delete(HttpServletRequest httpRequest) {
        Long userId = (Long) httpRequest.getAttribute("userId");
        if (userId == null) userId = 1L;
        userPreferencesService.deleteByUserId(userId);
        return ApiResponse.success();
    }
}
