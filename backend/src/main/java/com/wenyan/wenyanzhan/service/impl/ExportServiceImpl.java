package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.ExportJobVO;
import com.wenyan.wenyanzhan.entity.Classes;
import com.wenyan.wenyanzhan.entity.ExportJobs;
import com.wenyan.wenyanzhan.mapper.ClassesMapper;
import com.wenyan.wenyanzhan.mapper.ExportJobsMapper;
import com.wenyan.wenyanzhan.mapper.ExportMapper;
import com.wenyan.wenyanzhan.service.ExportService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;


/**
 * 教师端数据导出服务。
 * 同步生成 CSV（UTF-8 BOM，Excel 可直接打开），落盘到 export-files/ 目录并写入 export_jobs 记录。
 */
@Slf4j
@Service
public class ExportServiceImpl implements ExportService {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** 导出文件根目录（由配置注入，默认 backend 运行目录下 export-files） */
    @Value("${export.file-dir:export-files}")
    private String exportDir;

    @Resource
    private ExportMapper exportMapper;

    @Resource
    private ExportJobsMapper exportJobsMapper;

    @Resource
    private ClassesMapper classesMapper;

    @Override
    @Transactional
    public ExportJobVO create(String type, String scope, Long operatorId, Integer operatorRole) {
        requireTeacherRole(operatorRole);
        if (type == null || type.isBlank()) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "导出类型不能为空");
        }

        Long classId = parseScopeClassId(scope);
        String scopeText = "全部班级";
        if (classId != null) {
            Classes c = requireOwnClass(classId, operatorId, operatorRole);
            scopeText = c.getName();
        }

        // 1) 组装 CSV 内容
        List<String[]> rows = buildCsv(type, classId, operatorId);
        if (rows.isEmpty()) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "没有可导出的数据");
        }
        String fileName = buildFileName(type, classId, operatorId);
        String storedPath = writeCsv(fileName, rows);

        // 2) 落库（scope 存 JSON：{type, classId} 便于回显）
        ExportJobs job = new ExportJobs();
        job.setUserId(operatorId);
        job.setClassId(classId);
        job.setScope(scopeJson(type, classId));
        job.setStatus(1);
        job.setFileUrl(storedPath);
        job.setExpiresAt(LocalDateTime.now().plusDays(7));
        job.setCreatedAt(LocalDateTime.now());
        exportJobsMapper.insert(job);

        long dataRows = rows.size() - 1; // 数据行数（不含表头）
        return toVO(job, type, scopeText, dataRows);
    }

    @Override
    public List<ExportJobVO> list(Long operatorId, Integer operatorRole) {
        requireTeacherRole(operatorRole);
        List<ExportJobs> jobs = exportJobsMapper.selectList(
                new LambdaQueryWrapper<ExportJobs>()
                        .eq(ExportJobs::getUserId, operatorId)
                        .orderByDesc(ExportJobs::getId));
        List<ExportJobVO> result = new ArrayList<>(jobs.size());
        for (ExportJobs j : jobs) {
            String type = scopeType(j.getScope());
            String scopeText = resolveScopeName(j, operatorId, operatorRole);
            long rows = countCsvDataRows(j.getFileUrl());
            result.add(toVO(j, type, scopeText, rows));
        }
        return result;
    }

    @Override
    public ExportJobVO detail(Long id, Long operatorId, Integer operatorRole) {
        requireTeacherRole(operatorRole);
        ExportJobs j = getOwnedJob(id, operatorId);
        String type = scopeType(j.getScope());
        return toVO(j, type, resolveScopeName(j, operatorId, operatorRole), countCsvDataRows(j.getFileUrl()));
    }

    @Override
    public File resolveFile(Long id, Long operatorId, Integer operatorRole) {
        requireTeacherRole(operatorRole);
        ExportJobs j = getOwnedJob(id, operatorId);
        if (j.getStatus() == null || j.getStatus() != 1 || j.getFileUrl() == null || j.getFileUrl().isBlank()) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "导出文件不存在或未就绪");
        }
        File f = new File(dir().toFile(), j.getFileUrl());
        if (!f.exists()) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "导出文件已被清理");
        }
        return f;
    }

    /* ==================== CSV 构建 ==================== */

    private List<String[]> buildCsv(String type, Long classId, Long operatorId) {
        List<String[]> rows = new ArrayList<>();
        switch (type) {
            case "班级成绩" -> {
                rows.add(fields("学号", "姓名", "练习次数", "累计作答", "正确率(%)", "练习时长(分)", "已掌握词汇"));
                for (Map<String, Object> r : exportMapper.gradeByClass(classId, operatorId)) {
                    rows.add(fields(str(r.get("student_number")), str(r.get("student_name")),
                            intText(r.get("sessions")), intText(r.get("attempts")), intText(r.get("accuracy")),
                            intText(r.get("minutes")), intText(r.get("vocab_mastered"))));
                }
            }
            case "错题汇总" -> {
                // 按题目聚合：错误率最高的题目排前，并附答错学生名单
                rows.add(fields("题干", "题型", "作答人次", "答错人次", "错误率(%)", "最近答错时间", "答错学生"));
                for (Map<String, Object> r : exportMapper.wrongQuestionStats(classId, operatorId)) {
                    rows.add(fields(str(r.get("stem")), typeText(r.get("question_type")),
                            intText(r.get("total_attempts")), intText(r.get("wrong_attempts")),
                            intText(r.get("error_rate")), str(r.get("last_wrong_at")),
                            str(r.get("wrong_names"))));
                }
            }
            case "学习时长" -> {
                rows.add(fields("学号", "姓名", "练习会话", "练习时长(分)", "首次训练", "最近训练"));
                for (Map<String, Object> r : exportMapper.minutesByClass(classId, operatorId)) {
                    rows.add(fields(str(r.get("student_number")), str(r.get("student_name")),
                            intText(r.get("sessions")), intText(r.get("minutes")),
                            str(r.get("first_day")), str(r.get("last_day"))));
                }
            }
            case "词汇掌握" -> {
                rows.add(fields("学号", "姓名", "学习词条", "已掌握", "薄弱词", "累计学习"));
                for (Map<String, Object> r : exportMapper.vocabByClass(classId, operatorId)) {
                    rows.add(fields(str(r.get("student_number")), str(r.get("student_name")),
                            intText(r.get("vocab_total")), intText(r.get("vocab_mastered")),
                            intText(r.get("vocab_weak")), intText(r.get("total_learns"))));
                }
            }
            default -> throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "不支持的导出类型：" + type);
        }
        return rows;
    }

    private String writeCsv(String fileName, List<String[]> rows) {
        try {
            Path d = dir();
            Files.createDirectories(d);
            Path target = d.resolve(fileName);
            try (Writer w = new OutputStreamWriter(new FileOutputStream(target.toFile()), StandardCharsets.UTF_8)) {
                w.write('\uFEFF'); // UTF-8 BOM，Excel 兼容
                for (String[] row : rows) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < row.length; i++) {
                        if (i > 0) sb.append(',');
                        sb.append(escapeCsv(row[i]));
                    }
                    sb.append('\n');
                    w.write(sb.toString());
                }
            }
            return fileName;
        } catch (Exception e) {
            log.error("写导出文件失败: {}", fileName, e);
            throw new BusinessException(ApiResultCode.INTERNAL_ERROR.getCode(), "导出文件生成失败");
        }
    }

    private String escapeCsv(String v) {
        if (v == null) return "";
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    private String buildFileName(String type, Long classId, Long operatorId) {
        String cls = classId == null ? "all" : "c" + classId;
        return "export_" + type + "_" + cls + "_" + System.currentTimeMillis() + ".csv";
    }

    private long countCsvDataRows(String relative) {
        if (relative == null || relative.isBlank()) return 0;
        File f = new File(dir().toFile(), relative);
        if (!f.exists()) return 0;
        try {
            List<String> lines = Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
            return Math.max(0, lines.size() - 1);
        } catch (Exception e) {
            return 0;
        }
    }

    private Path dir() {
        return Path.of(exportDir).toAbsolutePath();
    }

    private String resolveScopeName(ExportJobs j, Long operatorId, Integer operatorRole) {
        if (j.getClassId() == null) return "全部班级";
        Classes c = classesMapper.selectById(j.getClassId());
        return c == null ? "班级" + j.getClassId() : c.getName();
    }

    private ExportJobVO toVO(ExportJobs j, String type, String scopeText, long rows) {
        String status = switch (j.getStatus() == null ? 0 : j.getStatus()) {
            case 1 -> "success";
            case 2 -> "failed";
            default -> "processing";
        };
        ExportJobVO vo = new ExportJobVO();
        vo.setId(j.getId());
        vo.setType(type);
        vo.setScope(scopeText);
        vo.setStatus(status);
        vo.setCreatedAt(j.getCreatedAt() == null ? "" : j.getCreatedAt().format(DT));
        vo.setSize(fmtSize(j.getStatus(), j.getFileUrl()));
        vo.setRows(rows);
        vo.setFileUrl(j.getFileUrl());
        return vo;
    }

    private String fmtSize(Integer status, String relative) {
        if (status == null || status != 1 || relative == null || relative.isBlank()) return "-";
        File f = new File(dir().toFile(), relative);
        if (!f.exists()) return "-";
        long kb = f.length() / 1024;
        return kb == 0 ? "1 KB" : kb + " KB";
    }

    /* ==================== 归属校验 ==================== */

    private void requireTeacherRole(Integer role) {
        if (role == null || (role != 2 && role != 3)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
    }

    private Classes requireOwnClass(Long classId, Long operatorId, Integer operatorRole) {
        Classes c = classesMapper.selectById(classId);
        if (c == null) throw new BusinessException(ApiResultCode.NOT_FOUND);
        boolean isAdmin = operatorRole != null && operatorRole == 3;
        if (!isAdmin && !Objects.equals(c.getTeacherId(), operatorId)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
        return c;
    }

    private ExportJobs getOwnedJob(Long id, Long operatorId) {
        ExportJobs j = exportJobsMapper.selectById(id);
        if (j == null) throw new BusinessException(ApiResultCode.NOT_FOUND);
        if (!Objects.equals(j.getUserId(), operatorId)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
        return j;
    }

    private Long parseScopeClassId(String scope) {
        if (scope == null || scope.isBlank() || "all".equalsIgnoreCase(scope)) return null;
        try {
            return Long.parseLong(scope.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException(ApiResultCode.PARAM_INVALID.getCode(), "导出范围不合法");
        }
    }

    /* ==================== 工具 ==================== */

    private String[] fields(String... vals) {
        return vals;
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private String intText(Object v) {
        return v == null ? "0" : String.valueOf(v);
    }

    /** 题型枚举转中文标签 */
    private String typeText(Object v) {
        if (v == null) return "";
        return switch (String.valueOf(v)) {
            case "single_choice" -> "单选";
            case "multi_choice" -> "多选";
            case "translation" -> "翻译";
            case "punctuation" -> "断句";
            case "judge" -> "判断";
            case "fill", "fill_blank" -> "填空";
            default -> String.valueOf(v);
        };
    }

    /** 极简工具集 */

    /** 组装 scope 存储串：{type, classId} */
    private String scopeJson(String type, Long classId) {
        return "{\"type\":\"" + type + "\",\"classId\":" + (classId == null ? "null" : classId) + "}";
    }

    /** 从 scope JSON 提取 type */
    private String scopeType(String scope) {
        if (scope == null || scope.isBlank()) return "";
        int ti = scope.indexOf("\"type\"");
        if (ti >= 0) {
            int ci = scope.indexOf(':', ti);
            int q1 = scope.indexOf('"', ci + 1);
            int q2 = scope.indexOf('"', q1 + 1);
            if (q1 >= 0 && q2 > q1) return scope.substring(q1 + 1, q2);
        }
        return scope;
    }
}