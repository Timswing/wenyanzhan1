package com.wenyan.wenyanzhan.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Arrays;
import java.util.List;

/**
 * 掌握度算法可配置参数（对应 mastery-algorithm.md 第0节参数速查表）
 */
@Data
@ConfigurationProperties(prefix = "mastery")
public class MasteryProperties {

    /**
     * 首次学习默认掌握度
     */
    private int firstMastery = 20;

    /**
     * 复习间隔表（天）
     */
    private List<Integer> intervals = Arrays.asList(1, 2, 4, 7, 15, 30);

    /**
     * 答错后间隔回退档数
     */
    private int rollbackSteps = 2;

    /**
     * 答对基础增益
     */
    private double baseGain = 8.0;

    /**
     * 答错基础降幅。任务规格命名为 wrongDecay，对应算法文档中的 base_loss。
     */
    private double wrongDecay = 10.0;

    /**
     * 每天逾期衰减值（掌握度/天）
     */
    private double timeDecayPerDay = 0.5;

    /**
     * 薄弱触发：累计错误阈值
     */
    private int weakErrorThreshold = 3;

    /**
     * 薄弱触发：掌握度阈值
     */
    private int weakMasteryThreshold = 30;

    /**
     * 薄弱解除：掌握度阈值
     */
    private int weakReleaseThreshold = 50;

    /**
     * 已掌握阈值（掌握度达到此值视为已掌握）
     */
    private int masteredThreshold = 60;

    /**
     * 每日每用户任务生成上限
     */
    private int dailyTaskLimit = 50;

    /**
     * 复习优先级权重：逾期天数
     */
    private double priorityW1 = 1.0;

    /**
     * 复习优先级权重：错误权重
     */
    private double priorityW2 = 4.0;

    /**
     * 复习优先级权重：掌握度差距
     */
    private double priorityW3 = 0.3;
}
