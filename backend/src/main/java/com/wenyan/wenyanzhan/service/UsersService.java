package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.entity.Users;

import java.util.List;

public interface UsersService extends IService<Users> {

    /**
     * 根据条件分页查询用户
     *
     * @param page           分页对象
     * @param role           角色筛选
     * @param studentName    学生姓名筛选
     * @param studentNumber  学号筛选
     * @return 分页结果
     */
    IPage<Users> selectPageWithCondition(Page<Users> page, Integer role, String studentName, String studentNumber);

    /**
     * 根据ID集合批量查询用户
     *
     * @param ids 用户ID集合
     * @return 用户列表
     */
    List<Users> selectByIds(List<Long> ids);

    /**
     * 根据角色查询用户列表
     *
     * @param role 角色类型
     * @return 用户列表
     */
    List<Users> selectByRole(Integer role);

    /**
     * 根据学号查询用户（登录用）
     *
     * @param studentNumber 学号
     * @return 用户信息
     */
    Users selectByStudentNumber(String studentNumber);

    /**
     * 根据ID集合批量删除用户
     *
     * @param ids 用户ID集合
     * @return 受影响行数
     */
    int deleteByIds(List<Long> ids);
}
