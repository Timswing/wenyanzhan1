package com.wenyan.wenyanzhan.dto.request;

import lombok.Data;

import java.io.Serializable;

/**
 * 学生注册请求（class_code 对应 Java classCode，Jackson SNAKE_CASE → JSON class_code）
 */
@Data
public class RegisterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 班级码（前端新增字段，后续用于校验班级有效性） */
    private String classCode;

    /** 学号 */
    private String studentNumber;

    /** 姓名 */
    private String studentName;

    /** 密码 */
    private String password;

    /** 角色：1-学生 2-教师 3-管理员 */
    private Integer role;
}
