package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.mapper.UsersMapper;
import com.wenyan.wenyanzhan.service.UsersService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UsersServiceImpl extends ServiceImpl<UsersMapper, Users> implements UsersService {

    @Override
    public IPage<Users> selectPageWithCondition(Page<Users> page, Integer role, String studentName, String studentNumber) {
        return baseMapper.selectPageWithCondition(page, role, studentName, studentNumber);
    }

    @Override
    public List<Users> selectByIds(List<Long> ids) {
        return baseMapper.selectByIds(ids);
    }

    @Override
    public List<Users> selectByRole(Integer role) {
        return baseMapper.selectByRole(role);
    }

    @Override
    public Users selectByStudentNumber(String studentNumber) {
        return baseMapper.selectByStudentNumber(studentNumber);
    }

    @Override
    public int deleteByIds(List<Long> ids) {
        return baseMapper.deleteByIds(ids);
    }
}
