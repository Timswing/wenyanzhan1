package com.wenyan.wenyanzhan.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.wenyan.wenyanzhan.common.ApiResponse;
import com.wenyan.wenyanzhan.dto.request.BaseRequest;
import com.wenyan.wenyanzhan.dto.response.PageResult;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.service.UsersService;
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
 * 用户控制器
 */
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UsersController {

    private final UsersService usersService;

    /**
     * 分页查询用户
     */
    @GetMapping("/page")
    public ApiResponse<PageResult<Users>> page(BaseRequest request, Integer role, String studentName, String studentNumber) {
        Page<Users> page = new Page<>(request.getPage(), request.getPageSize());
        IPage<Users> result = usersService.selectPageWithCondition(page, role, studentName, studentNumber);
        return ApiResponse.success(PageResult.fromPage(result));
    }

    /**
     * 根据ID查询用户
     */
    @GetMapping("/{id}")
    public ApiResponse<Users> getById(@PathVariable Long id) {
        return ApiResponse.success(usersService.getById(id));
    }

    /**
     * 根据角色查询用户列表
     */
    @GetMapping("/role/{role}")
    public ApiResponse<List<Users>> selectByRole(@PathVariable Integer role) {
        return ApiResponse.success(usersService.selectByRole(role));
    }

    /**
     * 新增用户
     */
    @PostMapping
    public ApiResponse<Void> save(@RequestBody Users entity) {
        usersService.save(entity);
        return ApiResponse.success();
    }

    /**
     * 更新用户
     */
    @PutMapping
    public ApiResponse<Void> update(@RequestBody Users entity) {
        usersService.updateById(entity);
        return ApiResponse.success();
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        usersService.removeById(id);
        return ApiResponse.success();
    }

    /**
     * 批量删除用户
     */
    @DeleteMapping("/batch")
    public ApiResponse<Void> deleteBatch(@RequestBody List<Long> ids) {
        usersService.deleteByIds(ids);
        return ApiResponse.success();
    }
}
