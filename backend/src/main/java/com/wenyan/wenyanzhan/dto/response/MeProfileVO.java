package com.wenyan.wenyanzhan.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 当前用户资料（我的页面）
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class MeProfileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;

    /** 1-学生 2-教师 3-管理员 */
    private Integer role;

    private String name;

    /** 学号/教师工号（登录账号） */
    private String studentNumber;

    private String createdAt;
}
