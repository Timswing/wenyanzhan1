# 三模块可配置参数汇总表

> 版本：v1.0
> 日期：2026-08-11
> 来源：[mastery-algorithm.md](file:///c:/Users/Admin（无密码）/classical-style-of-writing-demo/algorithm/mastery-algorithm.md) + [review-task-algorithm.md](file:///c:/Users/Admin（无密码）/classical-style-of-writing-demo/algorithm/review-task-algorithm.md) + [normalize-answer-algorithm.md](file:///c:/Users/Admin（无密码）/classical-style-of-writing-demo/algorithm/normalize-answer-algorithm.md)

---

## 一、全部参数（跨模块总览）

| 编号 | 所属模块 | 参数名 | 默认值 | 取值范围 | 类型 | 影响 | 调参建议位置 |
|---|---|---|---|---|---|---|---|
| C01 | 一 | DEFAULT_MASTERY | 20 | 0–100 | int | 首次学习掌握度基线 | §5 mastery-algorithm |
| C02 | 一 | intervals | [1,2,4,7,15,30] | int[]（非空、升序） | int[] | 复习间隔档位 | 同上 |
| C03 | 一 | rollback_steps | 2 | 1–6 | int | 答错后间隔回退档数 | 同上 |
| C04 | 一 | beyond_max_strategy | hold | hold / grow | enum | 超出表尾后策略 | 同上 |
| C05 | 一 | base_gain | 8 | >0 | float | 答对基础增益 | 同上 |
| C06 | 一 | base_loss | 10 | >0 | float | 答错基础降幅 | 同上 |
| C07 | 一 | gain_difficulty_weight | d/3 | 单调增函数 | func | 答对时难度权重（越难升越多） | 同上 |
| C08 | 一 | loss_difficulty_weight | (6-d)/3 | 单调减函数 | func | 答错时难度权重（越难扣越少） | 同上 |
| C09 | 一 | gain_streak_weight | 1+log₂(s+1) | 单调增函数 | func | 答对连对奖励权重 | 同上 |
| C10 | 一 | time_decay_per_day | 0.5 | ≥0 | float | 每天逾期的掌握度衰减值 | 同上 |
| C11 | 一 | reset_streak_on_error | false | true/false | bool | 答错后 streak 归零(true) 还是减 1(false) | 同上 |
| C12 | 一 | weak_error_threshold | 3 | ≥1 | int | 薄弱触发：累计错误阈值 | 同上 |
| C13 | 一 | weak_mastery_threshold | 30 | 0–100 | float | 薄弱触发：掌握度阈值 | 同上 |
| C14 | 一 | weak_release_threshold | 50 | 0–100 | float | 薄弱解除：掌握度阈值 | 同上 |
| C15 | 一 | require_both_release | false | true/false | bool | 解除是否需同时满足多条件 | 同上 |
| C16 | 二 | w1 | 1.0 | ≥0 | float | 逾期天数权重 | §7 review-task-algorithm |
| C17 | 二 | w2 | 4.0 | ≥0 | float | 错误权重权重 | 同上 |
| C18 | 二 | w3 | 0.3 | ≥0 | float | 掌握度权重 | 同上 |
| C19 | 二 | daily_task_limit | 50 | ≥1 | int | 每日每用户任务生成上限 | 同上 |
| C20 | 二 | object_types | [word, mistake, knowledge_point, article_sentence, article] | string[] | list | 扫描的对象类型（含错题） | 同上 |
| C21 | 二 | dedup_window | pending | pending / today / all | enum | 去重判定窗口 | 同上 |
| C22 | 二 | error_weight_type | log_count | log_count / raw_count / error_rate | enum | 错误权重口径 | 同上 |
| C23 | 三 | trim_whitespace | true | true/false | bool | 是否去除首尾空白 | §8 normalize-answer-algorithm |
| C24 | 三 | preserve_punctuation | true | true/false | bool | 是否保留标点 | 同上 |
| C25 | 三 | convert_fan_to_jian | true | true/false | bool | 是否繁转简 | 同上 |
| C26 | 三 | convert_jian_to_fan | false | true/false | bool | 是否简转繁（与C25互斥） | 同上 |
| C27 | 三 | case_sensitive | false | true/false | bool | 大小写是否敏感 | 同上 |
| C28 | 三 | variant_map | 默认表(峯→峰等) | Map<Char,Char> | map | 异体字映射表（单表不分级） | 同上 |
| C29 | 三 | enable_fuzzy_match | false | true/false | bool | 是否启用近似匹配（一期关闭） | 同上 |
| C30 | 三 | fuzzy_tolerance | 1 | 0–3 | int | 近似匹配容错字数 | 同上 |

**总计：30 个可配置参数**（模块一 15 个 + 模块二 7 个 + 模块三 8 个）

---

## 二、按模块分组

### 2.1 模块一：掌握度计算

| 参数 | 默认值 | 说明 | 调整效果 |
|---|---|---|---|
| DEFAULT_MASTERY | 20 | 首次学习掌握度 | 提高→学生起步更快；降低→更符合"从零开始"直觉 |
| intervals | [1,2,4,7,15,30] | 间隔表 | 缩短→复习更密，适合应试；加长→适合长期记忆 |
| rollback_steps | 2 | 答错回退档数 | 增大→答错惩罚更强；1 档更温和 |
| base_gain | 8 | 答对基础增益 | 增大→掌握度增长更快，容易突破 100 clamp |
| base_loss | 10 | 答错基础降幅 | 增大→答错惩罚更重；建议 > base_gain×0.5 |
| gain_difficulty_weight | d/3 | 答对难度权重 | 曲线越陡→越鼓励做难题 |
| loss_difficulty_weight | (6-d)/3 | 答错难度权重 | 曲线越陡→越宽容难题错误 |
| gain_streak_weight | 1+log₂(s+1) | 连对奖励 | 底数换为 10 奖励更慢；换 sqrt 更快 |
| time_decay_per_day | 0.5 | 每天衰减值 | 1.0→久未复习掌握度下降更快 |
| reset_streak_on_error | false | 答错 streak 策略 | true 归零更严格；false 减 1 更宽容 |
| weak_error_threshold | 3 | 错误数触发阈值 | 增大→更难触发薄弱；2 更敏感 |
| weak_mastery_threshold | 30 | 掌握度触发阈值 | 40→触发更敏感；20 更迟钝 |
| weak_release_threshold | 50 | 掌握度解除阈值 | 60→解除更难；40 更容易 |

### 2.2 模块二：复习任务生成

| 参数 | 默认值 | 说明 | 调整效果 |
|---|---|---|---|
| w1 | 1.0 | 逾期天数权重 | 2.0→逾期项目排更前 |
| w2 | 4.0 | 错误权重权重 | 2.0→错误项弱化；6.0→错题更优先 |
| w3 | 0.3 | 掌握度权重 | 0.1→掌握度差距影响更小；0.6 更大 |
| daily_task_limit | 50 | 每日上限 | 100→学生复习更多；30 更节制 |
| object_types | [word, mistake, knowledge_point, article_sentence, article] | 扫描对象类型 | 含错题(mistake)为独立类型 |
| dedup_window | pending | 去重窗口 | today 允许跨天重复生成 |
| error_weight_type | log_count | 错误权重口径 | raw_count 长尾爆炸；error_rate 对新用户友好 |

### 2.3 模块三：挖空答案标准化

| 参数 | 默认值 | 说明 | 调整效果 |
|---|---|---|---|
| trim_whitespace | true | 去除首尾空白 | false 保留首尾空白（罕见需求） |
| preserve_punctuation | true | 保留标点 | false 宽容标点差异 |
| convert_fan_to_jian | true | 繁转简 | false 不处理繁简 |
| case_sensitive | false | 大小写敏感 | true 严格区分（英文题） |
| variant_map | 默认表 | 异体字映射 | 可覆盖为自定义表 |
| enable_fuzzy_match | false | 模糊匹配 | true 容错 1 字（一期关闭） |

---

## 三、互斥参数说明

| 互斥组 | 参数 A | 参数 B | 规则 |
|---|---|---|---|
| 繁简方向 | convert_fan_to_jian | convert_jian_to_fan | 仅一个为 true；都 true 时 fan_to_jian 优先；都 false 不转换 |

---

## 四、调参风险提示

| 修改对象 | 风险 |
|---|---|
| C05+C06 升降幅度 | 太大 → mastery 频繁 0/100 夹边；太小 → 进度感知弱 |
| C08 答错难度权重 | 若改为 `d/3`（难题扣更多）→ 学生容易因难题受挫，谨慎 |
| C18 w3 | 若改为 3.0 → 掌握度项 0-300 压倒逾期(0-30)和错误(0-20)，优先级排序失衡 |
| C22 error_weight_type | 若改为 raw_count → 错 100 次 vs 3 次差 33 倍，优先级被老用户刷屏 |
| C24 preserve_punctuation | 改为 false 后，N14（标点差异判错）和 N15（关闭后匹配）的断言需反转 |
| C28 variant_map | 覆盖后会影响所有依赖默认异体字映射的测试（N3、N10、N11 等），需要更新断言 |
| C23 trim_whitespace | 关闭后首尾空白不再去除，可能导致更多判错；注意中间空白本就不处理 |

---

## 五、环境配置建议

建议将参数配置外置成 YAML / JSON，便于按环境切换：

```yaml
# application-algorithm.yml
algorithm:
  mastery:
    DEFAULT_MASTERY: 20
    intervals: [1, 2, 4, 7, 15, 30]
    rollback_steps: 2
    base_gain: 8
    base_loss: 10
    time_decay_per_day: 0.5
    weak_error_threshold: 3
    weak_mastery_threshold: 30
    weak_release_threshold: 50
  review_task:
    w1: 1.0
    w2: 4.0
    w3: 0.3
    daily_task_limit: 50
    object_types: [word, mistake, knowledge_point, article_sentence, article]
    dedup_window: pending
  normalize:
    trim_whitespace: true
    preserve_punctuation: true
    convert_fan_to_jian: true
    case_sensitive: false
    variant_map_version: v1.0
```

Java 中用 `@ConfigurationProperties(prefix = "algorithm.mastery")` 注入即可。

---

## 六、参数变更同步检查清单

每次修改任一参数后，需要同步：

| 步骤 | 说明 |
|---|---|
| 1 | 更新 `config-summary.md` 参数表 |
| 2 | 更新各算法文档 §0 参数速查表 |
| 3 | 运行测试用例，检查依赖该参数的断言是否需更新 |
| 4 | 运行优先级测试 PR1-PR6，保证高/中/低优先级排序关系不被破坏 |
| 5 | 运行掌握度边界 M5(连错触底) 和 M8(连对封顶)，验证 clamp 时机 |
| 6 | 运行模块三 N14/N15，验证标点开关行为 |
| 7 | 运行 N19/N20，验证中间空白/零宽字符保留行为 |

---

**文档结束**