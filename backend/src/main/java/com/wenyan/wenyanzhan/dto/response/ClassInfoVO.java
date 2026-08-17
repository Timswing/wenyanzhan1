package com.wenyan.wenyanzhan.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 班级信息（教师列表响应元素）
 * JSON 字段经全局 SNAKE_CASE 输出：class_code / student_count / created_at
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClassInfoVO {

    private Long id;

    private String name;

    /** 班级码（学生注册时使用） */
    private String classCode;

    /** 状态：active = 可加入，inactive = 停用/过期 */
    private String status;

    /** 在籍学生人数 */
    private Long studentCount;

    private LocalDateTime createdAt;
}