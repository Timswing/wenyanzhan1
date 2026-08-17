package com.wenyan.wenyanzhan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wenyan.wenyanzhan.dto.response.ClassInfoVO;
import com.wenyan.wenyanzhan.dto.response.ClassStudentVO;
import com.wenyan.wenyanzhan.entity.Classes;

import java.util.List;

/**
 * 班级服务
 */
public interface ClassesService extends IService<Classes> {

    /**
     * 教师本人班级列表（含在籍人数）；statusFilter: all / active / inactive
     */
    List<ClassInfoVO> listByTeacher(Long operatorId, Integer operatorRole, String statusFilter);

    /**
     * 创建班级（自动生成唯一班级码，默认有效）
     */
    Long createClass(Long operatorId, Integer operatorRole, String name);

    /**
     * 更新班级名称 / 启停班级码（status: active / inactive）
     */
    void updateClass(Long classId, Long operatorId, Integer operatorRole, String name, String status);

    /**
     * 轮换班级码（生成新唯一码，不影响既有成员）
     */
    String rotateClassCode(Long classId, Long operatorId, Integer operatorRole);

    /**
     * 查询本班在籍学生名单
     */
    List<ClassStudentVO> listStudents(Long classId, Long operatorId, Integer operatorRole);

    /**
     * 重置本班学生密码，返回新密码明文（交教师转达）
     */
    String resetStudentPassword(Long classId, Long studentId, Long operatorId, Integer operatorRole);
}