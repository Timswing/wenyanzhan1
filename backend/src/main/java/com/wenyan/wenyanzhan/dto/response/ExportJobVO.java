package com.wenyan.wenyanzhan.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 导出任务（前端 ExportTask 同构）
 * JSON 字段经全局 SNAKE_CASE 输出：created_at / file_url
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ExportJobVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    /** 导出类型：班级成绩/错题汇总/学习时长/词汇掌握/导出审计日志 */
    private String type;

    /** 导出范围说明（班级名或"全部班级"） */
    private String scope;

    /** 状态：success / processing / failed */
    private String status;

    /** 生成时间：yyyy-MM-dd HH:mm */
    private String createdAt;

    /** 文件大小（KB 文本，如 "48 KB"） */
    private String size;

    /** 数据行数 */
    private Long rows;

    /** 文件下载地址（内部相对路径） */
    private String fileUrl;
}