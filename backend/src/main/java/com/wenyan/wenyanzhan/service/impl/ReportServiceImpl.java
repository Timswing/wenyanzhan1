package com.wenyan.wenyanzhan.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.wenyan.wenyanzhan.common.ApiResultCode;
import com.wenyan.wenyanzhan.common.BusinessException;
import com.wenyan.wenyanzhan.dto.response.ClassInfoVO;
import com.wenyan.wenyanzhan.dto.response.ReportDtos;
import com.wenyan.wenyanzhan.entity.Articles;
import com.wenyan.wenyanzhan.entity.ClassMembers;
import com.wenyan.wenyanzhan.entity.Classes;
import com.wenyan.wenyanzhan.entity.Users;
import com.wenyan.wenyanzhan.mapper.ArticlesMapper;
import com.wenyan.wenyanzhan.mapper.ClassMembersMapper;
import com.wenyan.wenyanzhan.mapper.ClassesMapper;
import com.wenyan.wenyanzhan.mapper.ReportMapper;
import com.wenyan.wenyanzhan.mapper.UsersMapper;
import com.wenyan.wenyanzhan.service.ClassesService;
import com.wenyan.wenyanzhan.service.ReportService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 统计报表聚合服务。
 * ReportMapper 返回 List<Map> 原始行为，此处组装为前端同构 DTO（Jackson SNAKE_CASE 序列化）。
 */
@Service
public class ReportServiceImpl implements ReportService {

    private static final int LIMIT_TOP = 12;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final Map<String, String> TYPE_LABELS = Map.ofEntries(
            Map.entry("single_choice", "单选题"),
            Map.entry("multi_choice", "多选题"),
            Map.entry("fill_blank", "填空题"),
            Map.entry("translation", "翻译题"),
            Map.entry("punctuation", "断句题"),
            Map.entry("meaning_discrimination", "词义辨析"),
            Map.entry("context_judgment", "语境判断"),
            Map.entry("content_comprehension", "内容理解"),
            Map.entry("cultural_knowledge", "文化常识"));

    private static final Map<String, String> ACTION_LABELS = Map.of(
            "learn", "词汇学习",
            "answer", "刷题闯关",
            "recite", "篇章背诵",
            "review", "错题复习");

    @Resource
    private ReportMapper reportMapper;

    @Resource
    private ClassesMapper classesMapper;

    @Resource
    private ClassMembersMapper classMembersMapper;

    @Resource
    private UsersMapper usersMapper;

    @Resource
    private ArticlesMapper articlesMapper;

    @Resource
    private ClassesService classesService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /* ============ 学生 · 训练报告 ============ */

    @Override
    public ReportDtos.PracticeReport practiceReport(Long userId) {
        Map<String, Object> ov = reportMapper.practiceOverview(userId);
        List<Map<String, Object>> byDate = reportMapper.attemptsByDate(userId);

        ReportDtos.PracticeOverview overview = new ReportDtos.PracticeOverview(
                intVal(ov.get("total")),
                intVal(ov.get("accuracy")),
                intVal(ov.get("minutes")),
                streakDays(byDate));

        List<ReportDtos.BarItem> byType = new ArrayList<>();
        for (Map<String, Object> r : reportMapper.accuracyByType(userId)) {
            byType.add(new ReportDtos.BarItem(
                    TYPE_LABELS.getOrDefault(str(r.get("label")), str(r.get("label"))),
                    intVal(r.get("acc")), intVal(r.get("cnt"))));
        }

        List<ReportDtos.BarItem> byKnowledge = new ArrayList<>();
        for (Map<String, Object> r : reportMapper.accuracyByKnowledge(userId)) {
            byKnowledge.add(new ReportDtos.BarItem(str(r.get("label")), intVal(r.get("acc")), intVal(r.get("cnt"))));
        }

        List<ReportDtos.BarItem> byArticle = new ArrayList<>();
        for (Map<String, Object> r : reportMapper.accuracyByArticle(userId)) {
            byArticle.add(new ReportDtos.BarItem(str(r.get("label")), intVal(r.get("acc")), intVal(r.get("cnt"))));
        }

        return new ReportDtos.PracticeReport(overview, byType, byKnowledge, byArticle, byTime(byDate));
    }

    /** 连续学习天数：从最近作答日起往前连续即可，断档则为 0 */
    private int streakDays(List<Map<String, Object>> byDate) {
        List<LocalDate> days = byDate.stream()
                .map(r -> toLocalDate(r.get("day")))
                .filter(Objects::nonNull)
                .sorted(Comparator.reverseOrder())
                .toList();
        if (days.isEmpty()) {
            return 0;
        }
        int streak = 1;
        for (int i = 0; i + 1 < days.size(); i++) {
            if (ChronoUnit.DAYS.between(days.get(i + 1), days.get(i)) == 1) {
                streak++;
            } else {
                break;
            }
        }
        return streak;
    }

    /** 按作答日期规整为最近 N 周的正确率对比（周起点 = 最近作答日） */
    private List<ReportDtos.BarItem> byTime(List<Map<String, Object>> byDate) {
        List<Map<String, Object>> rows = byDate.stream()
                .filter(r -> toLocalDate(r.get("day")) != null)
                .toList();
        if (rows.isEmpty()) {
            return List.of();
        }
        LocalDate max = rows.stream()
                .map(r -> toLocalDate(r.get("day")))
                .max(Comparator.naturalOrder())
                .orElseThrow();

        Map<Integer, long[]> bucket = new LinkedHashMap<>();
        for (Map<String, Object> r : rows) {
            LocalDate d = toLocalDate(r.get("day"));
            int idx = (int) (ChronoUnit.DAYS.between(d, max) / 7);
            long[] agg = bucket.computeIfAbsent(idx, k -> new long[2]); // 0-总数 1-答对
            agg[0] += intVal(r.get("cnt"));
            agg[1] += intVal(r.get("correct"));
        }
        List<ReportDtos.BarItem> result = new ArrayList<>();
        int top = Math.min(bucket.size(), 4);
        for (int i = 0; i < top; i++) {
            long[] agg = bucket.get(i);
            long count = agg[0];
            int acc = count > 0 ? Math.round(agg[1] * 100f / count) : 0;
            String label = switch (i) {
                case 0 -> "最近一周";
                case 1 -> "上一周";
                case 2 -> "两周前";
                default -> i + "周前";
            };
            result.add(new ReportDtos.BarItem(label, acc, (int) count));
        }
        return result;
    }

    /* ============ 学生 · 背诵报告 ============ */

    @Override
    public ReportDtos.RecitationReport recitationReport(Long userId, Long articleId) {
        Articles a = articlesMapper.selectById(articleId);
        if (a == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        Map<String, Object> chars = reportMapper.articleCharCount(articleId);
        Map<String, Object> st = reportMapper.recitationStats(userId, articleId);
        int total = intVal(st.get("total"));
        int correct = intVal(st.get("correct"));
        int completion = total > 0 ? Math.round(correct * 100f / total) : 0;

        ReportDtos.RecitationStats stats = new ReportDtos.RecitationStats(
                completion,
                completion,
                intVal(st.get("minutes")),
                intVal(st.get("sessions")));

        List<Map<String, Object>> errRows = reportMapper.errorSentencesForUser(userId, articleId, LIMIT_TOP);
        List<ReportDtos.RecitationError> errs = new ArrayList<>();
        for (Map<String, Object> r : errRows) {
            errs.add(new ReportDtos.RecitationError(
                    intVal(r.get("id")),
                    str(r.get("sentence")),
                    str(r.get("error_blank")),
                    str(r.get("correct_answer")),
                    intVal(r.get("error_count"))));
        }

        List<ReportDtos.RecitationSuggestion> suggestions = buildSuggestions(a, completion, errs);

        return new ReportDtos.RecitationReport(
                articleId, a.getTitle(), a.getAuthor(), a.getDynasty(),
                intVal(chars.get("chars")), stats, errs, suggestions);
    }

    private List<ReportDtos.RecitationSuggestion> buildSuggestions(Articles a, int completion,
                                                                   List<ReportDtos.RecitationError> errs) {
        List<ReportDtos.RecitationSuggestion> list = new ArrayList<>();
        int id = 1;
        if (completion < 100) {
            list.add(new ReportDtos.RecitationSuggestion(id++, "背诵",
                    "重背《" + a.getTitle() + "》未掌握部分",
                    "篇目完成度仅 " + completion + "%，建议结合译文反复诵读"));
        }
        if (!errs.isEmpty()) {
            String words = errs.stream()
                    .limit(2)
                    .map(ReportDtos.RecitationError::correctAnswer)
                    .filter(s -> s != null && !s.isBlank())
                    .reduce((x, y) -> x + "「" + y + "」")
                    .map(s -> "「" + s + "」")
                    .orElse("相关字词");
            list.add(new ReportDtos.RecitationSuggestion(id++, "词汇",
                    "复习" + words + "等易错字词",
                    "这些挖空在多次练习中反复出错，需强化记忆"));
        }
        list.add(new ReportDtos.RecitationSuggestion(id++, "刷题",
                "完成《" + a.getTitle() + "》专项练习",
                "通过专项训练巩固识记，提升全篇背诵准确率"));
        return list;
    }

    /* ============ 教师 · 班级薄弱分析 ============ */

    @Override
    public ReportDtos.WeakAnalysis weakAnalysis(Long classId, Long operatorId, Integer operatorRole) {
        requireOwner(classId, operatorId, operatorRole);

        List<ReportDtos.WeakWord> weakWords = new ArrayList<>();
        List<Map<String, Object>> wwRows = reportMapper.weakWordsByClass(classId, LIMIT_TOP);
        double avgRate = wwRows.stream().mapToDouble(r -> intVal(r.get("error_rate"))).average().orElse(0);
        int rank = 1;
        for (Map<String, Object> r : wwRows) {
            int rate = intVal(r.get("error_rate"));
            String trend = rate > avgRate * 1.05 ? "up" : (rate < avgRate * 0.95 ? "down" : "flat");
            weakWords.add(new ReportDtos.WeakWord(rank++, str(r.get("word")),
                    longVal(r.get("unit_id")), str(r.get("unit_name")),
                    intVal(r.get("cnt")), rate, trend, dayText(r.get("last_wrong_at"))));
        }

        List<ReportDtos.ErrorSentence> errSentences = new ArrayList<>();
        int r2 = 1;
        for (Map<String, Object> r : reportMapper.errorSentencesByClass(classId, LIMIT_TOP)) {
            errSentences.add(new ReportDtos.ErrorSentence(r2++, str(r.get("sentence")),
                    "《" + str(r.get("title")) + "》", longVal(r.get("article_id")),
                    intVal(r.get("err_cnt")), intVal(r.get("err_rate")), dayText(r.get("last_wrong_at"))));
        }

        List<ReportDtos.HighFreqWrong> highFreq = new ArrayList<>();
        int r3 = 1;
        for (Map<String, Object> r : reportMapper.highFreqWrongByClass(classId, LIMIT_TOP)) {
            int wrong = intVal(r.get("wrong_count"));
            int attempts = intVal(r.get("attempts"));
            int rate = attempts > 0 ? Math.round(wrong * 100f / attempts) : 0;
            highFreq.add(new ReportDtos.HighFreqWrong(r3++, str(r.get("stem")),
                    longVal(r.get("unit_id")), str(r.get("unit_name")),
                    wrong, rate, dayText(r.get("last_wrong_at"))));
        }

        return new ReportDtos.WeakAnalysis(weakWords, errSentences, highFreq);
    }

    /* ============ 教师 · 学生详情 ============ */

    @Override
    public ReportDtos.StudentDetail studentDetail(Long classId, Long studentId,
                                                    Long operatorId, Integer operatorRole) {
        Classes c = requireOwner(classId, operatorId, operatorRole);
        Long cnt = classMembersMapper.selectCount(new LambdaQueryWrapper<ClassMembers>()
                .eq(ClassMembers::getClassId, classId)
                .eq(ClassMembers::getUserId, studentId)
                .isNull(ClassMembers::getLeftAt));
        if (cnt == null || cnt == 0) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "该学生不在本班");
        }
        Users u = usersMapper.selectById(studentId);
        if (u == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }

        ReportDtos.StudentProgress progress = buildProgress(studentId);

        List<ReportDtos.StudentTrajectory> trajectory = new ArrayList<>();
        for (Map<String, Object> r : reportMapper.trajectory(studentId, 20)) {
            long id = longVal(r.get("id"));
            String eventType = str(r.get("event_type"));
            String timeText = fmtTs(r.get("created_at"));
            trajectory.add(new ReportDtos.StudentTrajectory(id, timeText,
                    ACTION_LABELS.getOrDefault(eventType, eventType),
                    trajectoryDetail(eventType, str(r.get("object_type")), r.get("payload"))));
        }

        List<ReportDtos.StudentWrong> wrongs = new ArrayList<>();
        for (Map<String, Object> r : reportMapper.studentWrong(studentId, 20)) {
            // wrong_questions 无 user_answer 列，我的作答置空展示
            wrongs.add(new ReportDtos.StudentWrong(longVal(r.get("id")), str(r.get("stem")),
                    "", str(r.get("correct_answer")),
                    intVal(r.get("wrong_count")), dayText(r.get("time"))));
        }

        return new ReportDtos.StudentDetail(studentId, u.getStudentName(), u.getStudentNumber(),
                c.getName(), c.getId(), progress, trajectory, wrongs);
    }

    @Override
    public ReportDtos.StudentDetail studentDetailByStudent(Long studentId, Long operatorId, Integer operatorRole) {
        ClassMembers cm = classMembersMapper.selectOne(new LambdaQueryWrapper<ClassMembers>()
                .eq(ClassMembers::getUserId, studentId)
                .isNull(ClassMembers::getLeftAt)
                .orderByDesc(ClassMembers::getId)
                .last("LIMIT 1"));
        if (cm == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND.getCode(), "该学生暂未加入任何班级");
        }
        return studentDetail(cm.getClassId(), studentId, operatorId, operatorRole);
    }

    private ReportDtos.StudentProgress buildProgress(Long userId) {
        Map<String, Object> ov = reportMapper.practiceOverview(userId);
        Map<String, Object> voc = reportMapper.vocabularyStats(userId);
        int reciteTotal = 0;
        int reciteCompleted = 0;
        List<Map<String, Object>> recount = reportMapper.attemptsByDate(userId);
        // 背诵维度从学习轨迹回落：无真实维度数据时保持 0，避免造数
        return new ReportDtos.StudentProgress(
                intVal(voc.get("vocab_mastered")),
                intVal(voc.get("vocab_total")),
                reciteCompleted,
                reciteTotal,
                intVal(ov.get("accuracy")),
                reportMapper.countWrongByUser(userId),
                streakDays(recount));
    }

    private String trajectoryDetail(String eventType, String objectType, Object payload) {
        String label = ACTION_LABELS.getOrDefault(eventType, eventType);
        String target = str(objectType);
        String title = extractTitle(payload);
        if (title != null && !title.isBlank()) {
            return label + "《" + title + "》完成一次学习";
        }
        return label + (target.isBlank() ? "" : " · " + target);
    }

    private String extractTitle(Object payload) {
        if (payload == null) {
            return null;
        }
        try {
            if (payload instanceof Map<?, ?> m) {
                Object t = m.get("title");
                return t == null ? null : t.toString();
            }
            if (payload instanceof String s && !s.isBlank()) {
                var node = objectMapper.readTree(s);
                if (node.isObject() && node.hasNonNull("title")) {
                    return node.get("title").asText();
                }
            }
        } catch (Exception ignored) {
            // 容错：payload 非法时降级为通用描述
        }
        return null;
    }

    /* ============ 归属校验 ============ */

    private Classes requireOwner(Long classId, Long operatorId, Integer operatorRole) {
        Classes c = classesMapper.selectById(classId);
        if (c == null) {
            throw new BusinessException(ApiResultCode.NOT_FOUND);
        }
        boolean isAdmin = operatorRole != null && operatorRole == 3;
        if (!isAdmin && !Objects.equals(c.getTeacherId(), operatorId)) {
            throw new BusinessException(ApiResultCode.FORBIDDEN);
        }
        return c;
    }

    /* ============ 工具 ============ */

    private int intVal(Object v) {
        if (v instanceof Number n) {
            return n.intValue();
        }
        return v == null ? 0 : (int) Math.round(Double.parseDouble(v.toString()));
    }

    private long longVal(Object v) {
        if (v instanceof Number n) {
            return n.longValue();
        }
        return v == null ? 0L : Long.parseLong(v.toString());
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private LocalDate toLocalDate(Object v) {
        if (v instanceof LocalDate d) {
            return d;
        }
        if (v instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        if (v instanceof java.sql.Timestamp t) {
            return t.toLocalDateTime().toLocalDate();
        }
        if (v instanceof Date d) {
            return new java.sql.Date(d.getTime()).toLocalDate();
        }
        if (v instanceof LocalDateTime t) {
            return t.toLocalDate();
        }
        if (v != null) {
            try {
                return LocalDate.parse(v.toString().substring(0, 10));
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private String dayText(Object v) {
        LocalDate d = toLocalDate(v);
        return d == null ? "" : d.format(DAY);
    }

    private String fmtTs(Object v) {
        if (v instanceof LocalDateTime t) {
            return t.format(DT);
        }
        if (v instanceof java.sql.Timestamp t) {
            return t.toLocalDateTime().format(DT);
        }
        if (v instanceof Date d) {
            return new java.sql.Timestamp(d.getTime()).toLocalDateTime().format(DT);
        }
        if (v != null) {
            String s = v.toString();
            return s.length() >= 16 ? s.substring(0, 16) : s;
        }
        return "";
    }

    /* ============ 教师 · 班级看板 ============ */

    @Override
    public List<ReportDtos.ClassOverview> classOverviews(Long operatorId, Integer operatorRole) {
        List<ClassInfoVO> classes = classesService.listByTeacher(operatorId, operatorRole, "all");
        List<ReportDtos.ClassOverview> result = new ArrayList<>(classes.size());
        for (ClassInfoVO c : classes) {
            Map<String, Object> stats = reportMapper.classOverviewStats(c.getId());
            int students = intVal(stats.get("student_count"));
            int active = intVal(stats.get("active_count"));
            long total = longVal(stats.get("total_attempts"));
            long correct = longVal(stats.get("correct"));
            int accuracy = total > 0 ? (int) Math.round(correct * 100.0 / total) : 0;

            Map<LocalDate, Long> dayMap = new LinkedHashMap<>();
            for (Map<String, Object> r : reportMapper.classDailyAttempts(c.getId())) {
                LocalDate d = toLocalDate(r.get("day"));
                if (d != null) {
                    dayMap.put(d, longVal(r.get("cnt")));
                }
            }
            List<ReportDtos.DailyCount> daily = new ArrayList<>(7);
            for (int i = 6; i >= 0; i--) {
                LocalDate d = LocalDate.now().minusDays(i);
                daily.add(new ReportDtos.DailyCount(d.format(DAY), dayMap.getOrDefault(d, 0L)));
            }

            result.add(new ReportDtos.ClassOverview(c.getId(), c.getName(), c.getClassCode(), c.getStatus(),
                    students, active, accuracy, total, daily));
        }
        return result;
    }
}