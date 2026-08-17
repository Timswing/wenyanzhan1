package com.wenyan.wenyanzhan.service;

import com.wenyan.wenyanzhan.dto.response.ExportJobVO;

import java.io.File;
import java.util.List;

/**
 * 教师端数据导出服务
 */
public interface ExportService {

    /**
     * 创建导出任务并同步生成 CSV 文件。
     *
     * @param type      导出类型：班级成绩/错题汇总/学习时长/词汇掌握/导出审计日志
     * @param scope     'all' 标注全部班级，否则为班级ID字符串；空串视为全部
     * @param operatorId 操作者（教师/管理员）ID
     * @param operatorRole 操作者角色
     * @return 生成的导出任务记录
     */
    ExportJobVO create(String type, String scope, Long operatorId, Integer operatorRole);

    /**
     * 查询当前操作者名下的导出任务列表（倒序）
     */
    List<ExportJobVO> list(Long operatorId, Integer operatorRole);

    /**
     * 查询单个导出任务（校验归属）
     */
    ExportJobVO detail(Long id, Long operatorId, Integer operatorRole);

    /**
     * 校验归属并返回导出任务对应的物理 CSV 文件（供文件流下载）
     */
    File resolveFile(Long id, Long operatorId, Integer operatorRole);
}