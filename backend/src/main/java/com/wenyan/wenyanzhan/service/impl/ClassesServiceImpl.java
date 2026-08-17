package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.ClassInfoVO;
import com.wenyan.wenyanzhan.dto.response.ClassStudentVO;
import com.wenyan.wenyanzhan.entity.ClassMembers;
import com.wenyan.wenyanzhan.entity.Classes;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.mapper.ClassMembersMapper;
import com.wenyan.wenyanzhan.mapper.ClassesMapper;
import com.wenyan.wenyanzhan.mapper.UsersMapper;
import com.wenyan.wenyanzhan.service.ClassesService;
import com.wenyan.wenyanzhan.utils.PasswordUtils;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ClassesServiceImpl extends ServiceImpl<ClassesMapper, Classes> implements ClassesService {

    /** 默认重置密码 */
    private static final String DEFAULT_PASSWORD = "123456";

    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RNG = new SecureRandom();

    @Resource
    private ClassMembersMapper classMembersMapper;

    @Resource
    private UsersMapper usersMapper;

    @Resource
    private PasswordUtils passwordUtils;

    /** 归属校验：管理员(3)放行全部，教师仅本人班级 */
    private Classes requireOwner(Long classId, Long operatorId, Integer operatorRole) {
        Classes c = getById(classId);
        if (c == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        boolean isAdmin = operatorRole != null && operatorRole == 3;
        if (!isAdmin && !c.getTeacherId().equals(operatorId)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
        return c;
    }

    /** 生成未占用的 8 位班级码 */
    private String genUniqueCode() {
        for (int attempt = 0; attempt < 100; attempt++) {
            StringBuilder sb = new StringBuilder(8);
            for (int i = 0; i < 8; i++) {
                sb.append(CODE_CHARS.charAt(RNG.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            Long exists = count(new LambdaQueryWrapper<Classes>().eq(Classes::getClassCode, code));
            if (exists == 0) {
                return code;
            }
        }
        throw new BusinessException(ApiResultCode.INTERNAL_ERROR.getCode(), "班级码生成失败，请稍后重试");
    }

    @Override
    public List<ClassInfoVO> listByTeacher(Long operatorId, Integer operatorRole, String statusFilter) {
        boolean isAdmin = operatorRole != null && operatorRole == 3;
        LambdaQueryWrapper<Classes> qw = new LambdaQueryWrapper<>();
        if (!isAdmin) {
            qw.eq(Classes::getTeacherId, operatorId);
        }
        if ("active".equals(statusFilter)) {
            qw.eq(Classes::getCodeStatus, 1);
        } else if ("inactive".equals(statusFilter)) {
            qw.in(Classes::getCodeStatus, 2, 3);
        }
        qw.orderByDesc(Classes::getId);
        List<Classes> list = list(qw);

        List<ClassInfoVO> result = new ArrayList<>(list.size());
        for (Classes c : list) {
            boolean active = c.getCodeStatus() != null && c.getCodeStatus() == 1;
            ClassInfoVO vo = new ClassInfoVO(
                    c.getId(),
                    c.getName(),
                    c.getClassCode(),
                    active ? "active" : "inactive",
                    classMembersMapper.countActiveByClassId(c.getId()),
                    c.getCreatedAt());
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional
    public Long createClass(Long operatorId, Integer operatorRole, String name) {
        if (name == null || name.isBlank()) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "班级名称不能为空");
        }
        if (name.length() > 100) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "班级名称过长");
        }
        Classes c = new Classes();
        c.setName(name.trim());
        c.setTeacherId(operatorId);
        c.setClassCode(genUniqueCode());
        c.setCodeStatus(1);                     // 1-有效
        c.setCodeExpiresAt(null);               // 长期有效
        c.setCreatedAt(LocalDateTime.now());
        c.setUpdatedAt(LocalDateTime.now());
        save(c);
        return c.getId();
    }

    @Override
    @Transactional
    public void updateClass(Long classId, Long operatorId, Integer operatorRole, String name, String status) {
        requireOwner(classId, operatorId, operatorRole);
        LambdaUpdateWrapper<Classes> uw = new LambdaUpdateWrapper<>();
        uw.eq(Classes::getId, classId);
        if (name != null && !name.isBlank()) {
            uw.set(Classes::getName, name.trim());
        }
        if ("active".equals(status)) {
            uw.set(Classes::getCodeStatus, 1);
        } else if ("inactive".equals(status)) {
            uw.set(Classes::getCodeStatus, 3);  // 3-停用
        }
        update(uw);
    }

    @Override
    @Transactional
    public String rotateClassCode(Long classId, Long operatorId, Integer operatorRole) {
        requireOwner(classId, operatorId, operatorRole);
        String newCode = genUniqueCode();
        LambdaUpdateWrapper<Classes> uw = new LambdaUpdateWrapper<>();
        uw.eq(Classes::getId, classId).set(Classes::getClassCode, newCode);
        update(uw);
        return newCode;
    }

    @Override
    public List<ClassStudentVO> listStudents(Long classId, Long operatorId, Integer operatorRole) {
        requireOwner(classId, operatorId, operatorRole);
        List<ClassStudentVO> list = classMembersMapper.selectActiveStudents(classId);
        list.forEach(v -> v.setMasked(false));
        return list;
    }

    @Override
    @Transactional
    public String resetStudentPassword(Long classId, Long studentId, Long operatorId, Integer operatorRole) {
        requireOwner(classId, operatorId, operatorRole);
        // 学生必须属于该班且在籍
        Long cnt = classMembersMapper.selectCount(new LambdaQueryWrapper<ClassMembers>()
                .eq(ClassMembers::getClassId, classId)
                .eq(ClassMembers::getUserId, studentId)
                .isNull(ClassMembers::getLeftAt));
        if (cnt == null || cnt == 0) {
            throw new BusinessException(ApiResultCode.FORBIDDEN.getCode(), "该学生不属于此班级");
        }
        Users u = usersMapper.selectById(studentId);
        if (u == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        u.setPasswordHash(passwordUtils.encode(DEFAULT_PASSWORD));
        u.setUpdatedAt(LocalDateTime.now());
        usersMapper.updateById(u);
        return DEFAULT_PASSWORD;
    }
}