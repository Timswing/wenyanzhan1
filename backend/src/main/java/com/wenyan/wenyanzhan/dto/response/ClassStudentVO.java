package com.wenyan.wenyanzhan.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 班级学生（教师查看本班名单，响应元素）
 * JSON 字段经全局 SNAKE_CASE 输出：student_id / student_number
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClassStudentVO {

    private Long studentId;

    /** 学生姓名 */
    private String name;

    /** 学号（入班快照） */
    private String studentNumber;

    /** 是否脱敏（教师默认 false） */
    private Boolean masked = false;
}