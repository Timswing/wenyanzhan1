# 三大算法测试用例（B-04）

> 版本：v1.0
> 日期：2026-08-11
> 覆盖：模块一（掌握度）、模块二（任务生成+优先级）、模块三（挖空判定）

## 默认参数

| 参数 | 值 | 来源 |
|---|---|---|
| DEFAULT_MASTERY | 20 | [mastery-algorithm.md](file:///c:/Users/Admin（无密码）/classical-style-of-writing-demo/algorithm/mastery-algorithm.md) |
| base_gain / base_loss | 8 / 10 | 同上 |
| time_decay_per_day | 0.5 | 同上 |
| intervals | [1,2,4,7,15,30] | 同上 |
| rollback_steps | 2 | 同上 |
| reset_streak_on_error | false（减1） | 同上 |
| weak_error_threshold | 3 | 同上 |
| weak_mastery_threshold | 30 | 同上 |
| weak_release_threshold | 50 | 同上 |
| w1 / w2 / w3 | 1.0 / 4.0 / 0.3 | [review-task-algorithm.md](file:///c:/Users/Admin（无密码）/classical-style-of-writing-demo/algorithm/review-task-algorithm.md) |
| daily_task_limit | 50 | 同上 |
| dedup_window | pending | 同上 |
| trim_whitespace | true | [normalize-answer-algorithm.md](file:///c:/Users/Admin（无密码）/classical-style-of-writing-demo/algorithm/normalize-answer-algorithm.md) |

---

## 一、掌握度算法测试用例

> 函数：`process_answer()`
> 日期基准：today = 2026-08-11

| 用例编号 | 场景描述 | 输入参数 | 预期输出 | 备注 |
|---|---|---|---|---|
| M1 | 首次学习 | is_first_learn=true | mastery=20, streak=0, error=0, interval_index=0, due=08-12, is_weak=false | 首次学习短路返回，不经过薄弱判定 |
| M2 | 答对简单题 | mastery=20, d=1, streak=0, error=0, Δt=1, i=0, current_is_weak=false, correct=true | mastery=22.67, streak=1, error=0, i=1, due=08-13, is_weak=true | g=8×(1/3)×1=2.67；m'=22.67<30 触发薄弱 |
| M3 | 答对难题 | mastery=60, d=5, streak=5, error=0, Δt=7, i=3, current_is_weak=false, correct=true | mastery=100, streak=6, error=0, i=4, due=08-26, is_weak=false | g=8×(5/3)×3.585=47.81→clamp 100 |
| M4 | 答错题 | mastery=60, d=3, streak=2, error=1, Δt=4, i=2, current_is_weak=false, correct=false | mastery=50, streak=1, error=2, i=0, due=08-12, is_weak=false | ℓ=10×1=10；streak减1；间隔回退2档到0 |
| M5 | 连续全错降到0 | mastery=60, d=3, streak=3, error=0, Δt=0, i=3, current_is_weak=false, 连续答错6次 | mastery=0, streak=0, error=6, i=0, is_weak=true | 第3次错时error=3触发薄弱；第6次mastery触底0 |
| M6 | 长期未复习后答对 | mastery=70, d=3, streak=0, error=0, Δt=60, i=5, current_is_weak=false, correct=true | mastery=63, streak=1, error=0, i=5, due=09-10, is_weak=false, decay=15 | 逾期30天×0.5=衰减15；g=8→63 |
| M7 | 长期未复习后答错 | mastery=70, d=3, streak=0, error=0, Δt=60, i=5, current_is_weak=false, correct=false | mastery=45, streak=0, error=1, i=3, due=08-18, is_weak=false, decay=15 | 衰减15后m̃=55；ℓ=10→45；间隔回退到i=3 |

### M5 连续全错推演明细

| 第几次 | 答错前m | 衰减 | m̃ | ℓ | m' | streak' | error' | is_weak' |
|---|---|---|---|---|---|---|---|---|
| 1 | 60 | 0 | 60 | 10 | 50 | 2 | 1 | false |
| 2 | 50 | 0 | 50 | 10 | 40 | 1 | 2 | false |
| 3 | 40 | 0 | 40 | 10 | 30 | 0 | 3 | **true**（error≥3触发） |
| 4 | 30 | 0 | 30 | 10 | 20 | 0 | 4 | true |
| 5 | 20 | 0 | 20 | 10 | 10 | 0 | 5 | true |
| 6 | 10 | 0 | 10 | 10 | **0** | 0 | 6 | true |

### M8 连续全对推演明细

> 初始: mastery=20, d=3, s=0, e=0, i=0, 无逾期

| 第几次 | 答对前m | g（提升量） | m' | streak' | i' | interval(天) | is_weak' |
|---|---|---|---|---|---|---|---|
| 1 | 20 | 8×1×1=8.00 | 28.00 | 1 | 1 | 2 | true（m'=28<30 触发） |
| 2 | 28 | 8×1×2=16.00 | 44.00 | 2 | 2 | 4 | true（m'=44<50 未解除，保持） |
| 3 | 44 | 8×1×2.585=20.68 | 64.68 | 3 | 3 | 7 | false（m'=64.68≥50 解除） |
| 4 | 64.68 | 8×1×3=24.00 | 88.68 | 4 | 4 | 15 | false |
| 5 | 88.68 | 8×1×3.322=26.58 | **100**（clamp） | 5 | 5 | 30 | false |
| 6 | 100 | 8×1×3.585=28.68 | **100**（clamp） | 6 | 5（封顶） | 30 | false |

**最终输出**：mastery=100, streak=6, error=0, interval_index=5, is_weak=false

**验证点**：
- 第5次 mastery 从 88.68+26.58=115.26 → clamp 100
- 第6次已封顶，mastery 保持 100（g 仍计算但不超上限）
- 第3次 mastery=64.68≥50 → 薄弱解除（若之前 is_weak=true）
- 间隔第6次封顶在 i=5（30天），不再增长

---

## 二、复习任务生成测试用例

> 函数：`generate_review_tasks()`
> 日期基准：today = 2026-08-11
> 优先级公式：`priority = w1×逾期 + w2×ln(1+error) + w3×(100-mastery)`，**输出取整**

| 用例编号 | 场景描述 | 输入参数 | 预期输出 | 备注 |
|---|---|---|---|---|
| R1 | 正常到期生成 | 1个到期对象(word, due=08-10, error=2, mastery=50)，无已有任务 | 生成1条任务，priority=20 | 逾期1天；1+4×ln(3)+0.3×50=20.39→取整20 |
| R2 | 重复执行幂等【FR-01】 | 同R1，但已有1条pending任务(user=u1, word, word_id=w001) | 生成0条，skipped=1 | 去重：status=pending → 跳过 |
| R3 | 多对象同时到期 | 3个到期对象（见下方明细），无已有任务 | 生成3条，按priority降序：obj1>obj2>obj3 | 排序验证 |
| R4 | 手动刷新只补不删【FR-03】 | 已有2条任务(obj1=pending, obj2=done)，新增1个到期对象(obj4) | 生成1条(obj4)，obj1/obj2保留不删 | 只补不删原则 |
| R5 | 未到期不生成 | 1个对象(due=08-12, 明天)，无已有任务 | 生成0条 | due_at>today，不扫描 |
| R6 | 首次学习不生成 | 1个对象(due=08-10, last_reviewed_at=NULL) | 生成0条 | 首次学习不生成复习任务 |
| R7 | 限流截断 | 80个到期对象，无已有任务，daily_task_limit=50 | 生成50条（priority最高的50个），丢弃30条 | 按priority降序截断 |
| R8 | done任务不阻止生成 | 1个到期对象(word, word_id=w001)，已有1条done任务 | 生成1条新任务 | done≠pending，不阻止；但实际done后due_at>today不会被扫描到 |

### R3 多对象明细

| 对象 | object_type | due_at | error | mastery | priority（原始） | priority（取整） | 排序 |
|---|---|---|---|---|---|---|---|
| obj1 | word | 08-10（逾期1天） | 5 | 20 | 32.17 | 32 | 1 |
| obj2 | knowledge_point | 08-10（逾期1天） | 2 | 55 | 18.89 | 19 | 2 |
| obj3 | article_sentence | 08-11（今天到期） | 0 | 85 | 4.50 | 5 | 3 |

**验算**：
- obj1: `1×1 + 4×ln(6) + 0.3×80 = 1 + 7.17 + 24 = 32.17 → 取整32`
- obj2: `1×1 + 4×ln(3) + 0.3×45 = 1 + 4.39 + 13.5 = 18.89 → 取整19`
- obj3: `1×0 + 4×ln(1) + 0.3×15 = 0 + 0 + 4.5 = 4.50 → 取整5`

---

## 三、优先级排序测试用例【FR-02】

> 公式：`priority = w1×逾期 + w2×ln(1+error) + w3×(100-mastery)`，**输出取整**

| 用例编号 | 场景描述 | 输入参数 | priority（原始） | priority（取整） | 备注 |
|---|---|---|---|---|---|
| PR1 | 最高优先级 | 逾期5天, error=5, mastery=20 | 36.17 | **36** | 逾期+高错+低掌握，三项全高 |
| PR2 | 最低优先级 | 逾期0天, error=0, mastery=90 | 3.00 | **3** | 未逾期+无错+高掌握 |
| PR3 | 中等优先级 | 逾期3天, error=1, mastery=65 | 16.27 | **16** | 各项中等 |
| PR4 | 逾期主导 | 逾期30天, error=0, mastery=90 | 33.00 | **33** | 逾期项贡献30，占91% |
| PR5 | 掌握度主导 | 逾期0天, error=0, mastery=10 | 27.00 | **27** | 掌握度项=0.3×90=27 |
| PR6 | 错误权重 vs 逾期 | 对象A: 逾期0,error=10,mastery=50 vs 对象B: 逾期3,error=2,mastery=50 | A=24.59, B=22.39 | A=**25** > B=**22** | 错误多(ln(11)=2.40×4=9.59)略胜逾期(3) |

### PR1-PR6 验算

```
PR1:  1.0×5  + 4.0×ln(6)  + 0.3×80 = 5 + 7.17  + 24   = 36.17 → 36
PR2:  1.0×0  + 4.0×ln(1)  + 0.3×10 = 0 + 0     + 3    = 3.00  → 3
PR3:  1.0×3  + 4.0×ln(2)  + 0.3×35 = 3 + 2.77  + 10.5 = 16.27 → 16
PR4:  1.0×30 + 4.0×ln(1)  + 0.3×10 = 30+ 0     + 3    = 33.00 → 33
PR5:  1.0×0  + 4.0×ln(1)  + 0.3×90 = 0 + 0     + 27   = 27.00 → 27
PR6-A: 1.0×0 + 4.0×ln(11) + 0.3×50 = 0 + 9.59  + 15   = 24.59 → 25
PR6-B: 1.0×2 + 4.0×ln(4)  + 0.3×50 = 2 + 5.55  + 15   = 22.39 → 22
```

| 对象 | priority（取整） | 排序 |
|---|---|---|
| A（错误多） | 25 | 1 |
| B（逾期+少错） | 22 | 2 |

错误权重(9.59) 略胜逾期(3)，使错误多的 A 优先级更高。

---

## 四、挖空答案标准化判定算法测试用例

> 函数：`evaluate_cloze_answer()`
> 选项：默认配置（trim首尾空白, 保留标点, 繁转简, 大小写不敏感, variant_map默认表）

### 4.1 正常场景

| 用例编号 | 场景描述 | 输入参数 | 预期输出 | 备注 |
|---|---|---|---|---|
| N1 | 完全相等 | user="学而时习之", standard="学而时习之" | nu=学而时习之, ns=学而时习之, is_correct=true | 无需任何转换 |
| N2 | 繁转简正确 | user="學而時習之", standard="学而时习之" | nu=学而时习之, ns=学而时习之, is_correct=true | F4繁转简统一 |
| N3 | 异体字正确 | user="山峯", standard="山峰" | nu=山峰, ns=山峰, is_correct=true | F5 峯→峰 |
| N4 | 全角括号转半角后匹配 | user="學而時習之（註）", standard="学而时习之(注)" | nu=学而时习之(注), ns=学而时习之(注), is_correct=true | F1全角括号（→( + F4繁转简（學→学, 時→时, 習→习, 註→注） |
| N5 | 首尾空白去除 | user="  學而時習之  \n", standard="学而时习之" | nu=学而时习之, ns=学而时习之, is_correct=true | F2 trim去首尾空白（空格+换行） |
| N6 | 全角标点转半角后保留 | user="子曰：学而时习之，不亦说乎？", standard="子曰:学而时习之,不亦说乎?" | nu=子曰:学而时习之,不亦说乎?, ns=子曰:学而时习之,不亦说乎?, is_correct=true | F1全角标点→半角（：→: ，→, ？→?），两边一致后保留 |

### 4.2 边界场景

| 用例编号 | 场景描述 | 输入参数 | 预期输出 | 备注 |
|---|---|---|---|---|
| N7 | 首尾零宽字符 | user="\u200B學而時習之\u200B", standard="学而时习之" | nu=学而时习之, ns=学而时习之, is_correct=true | F2 trim去首尾零宽字符 |
| N8 | 大小写不敏感 | user="Confucius", standard="confucius" | nu=confucius, ns=confucius, is_correct=true | F6 lower |
| N9 | 大小写敏感 | 同上，但 options.case_sensitive=true | nu=Confucius, ns=confucius, is_correct=false | F6恒等 |
| N10 | 繁体转简体 | user="嶽麓書院説文解字", standard="岳麓书院说文解字" | nu=岳麓书院说文解字, ns=岳麓书院说文解字, is_correct=true | F4繁转简（嶽→岳, 書→书, 説→说） |
| N11 | 多异体字+繁简串联 | user="峯巒疊翠麤茶淡飯", standard="峰峦叠翠粗茶淡饭" | nu=峰峦叠翠粗茶淡饭, ns=峰峦叠翠粗茶淡饭, is_correct=true | F5异体(峯→峰, 麤→粗)+F4繁简(巒→峦, 疊→叠, 飯→饭) |
| N12 | 空输入 vs 空标准 | user="", standard="" | nu="", ns="", is_correct=true | 双空相等 |
| N13 | 空输入 vs 非空 | user="", standard="学而时习之" | nu="", ns=学而时习之, is_correct=false | 一者空一者非空 |

### 4.3 异常/易错场景

| 用例编号 | 场景描述 | 输入参数 | 预期输出 | 备注 |
|---|---|---|---|---|
| N14 | 标点差异导致错 | user="学而时习之，", standard="学而时习之" | nu=学而时习之, ns=学而时习之, is_correct=false | F1全角逗号→半角后仍保留逗号，preserve_punctuation=true 不匹配；想匹配需关闭保留标点 |
| N15 | 关闭标点后匹配 | 同N14，但 preserve_punctuation=false | nu=学而时习之, ns=学而时习之, is_correct=true | F3移除逗号 |
| N16 | 简转繁模式下 | user="学而时习之", standard="學而時習之", options: convert_fan_to_jian=false, convert_jian_to_fan=true | nu=學而時習之, ns=學而時習之, is_correct=true | 反向统一 |
| N17 | 自定义异体字覆盖 | user="山峯", standard="山锋", variant_map={"峯":"锋"} | nu=山锋, ns=山锋, is_correct=true | 峯→锋（非默认的峰） |
| N18 | 纯空白输入 | user="  \n\t  ", standard="" | nu="", ns="", is_correct=true | F2 trim去首尾空白后变空 |
| N19 | 中间空白保留 | user="學  而  時  習之", standard="学而时习之" | nu=学  而  时  习之, ns=学而时习之, is_correct=false | F2 trim只去首尾，中间空白保留，导致不匹配 |
| N20 | 中间零宽不被去除 | user="學\u200B而時習之", standard="学而时习之" | nu=学\u200B而时习之, ns=学而时习之, is_correct=false | F2 trim只去首尾，中间零宽字符保留，导致不匹配 |

---

## 五、覆盖度统计

| 算法 | 正常 | 边界 | 异常 | 总计 |
|---|---|---|---|---|
| 掌握度 | M2, M3, M4 | M1(首次), M5(连错触底), M8(连对封顶), M6/M7(长期未复习) | — | 8 |
| 任务生成 | R1, R3 | R2(幂等), R4(只补不删), R7(限流) | R5(未到期), R6(首次学习), R8(done去重) | 8 |
| 优先级 | PR1, PR2, PR3 | PR4(逾期主导), PR5(掌握度主导), PR6(错误vs逾期) | — | 6 |
| 挖空判定 | N1-N6 | N7(首尾零宽), N8/N9(大小写), N10/N11(繁+异体), N12/N13(空) | N14(标点差), N15(关标点), N16(简转繁), N17(自定义表), N18(纯空白), N19(中间空白), N20(中间零宽) | 20 |
| **合计** | 12 | 13 | 10 | **44** |

---

## 六、Java 单元测试建议（写给 C 同学）

```java
// 掌握度算法
@Test void testM1_firstLearn() { ... }   // mastery=20, is_weak=false（首次学习短路返回）
@Test void testM2_easyCorrect() { ... }  // mastery=22.67
@Test void testM3_hardCorrect() { ... }  // mastery=100 (clamp)
@Test void testM4_correct() { ... }      // mastery=50, streak=1
@Test void testM5_allWrong() { ... }     // mastery=0, is_weak=true
@Test void testM8_allCorrect() { ... }   // mastery=100 (clamp), 6次推演
@Test void testM6_longGapCorrect() { ... } // mastery=63, decay=15
@Test void testM7_longGapWrong() { ... }   // mastery=45, decay=15

// 任务生成
@Test void testR1_normalGenerate() { ... }
@Test void testR2_idempotent() { ... }
@Test void testR3_multiObjectSort() { ... }
@Test void testR4_refreshNoDelete() { ... }
@Test void testR5_notDue() { ... }
@Test void testR6_firstLearnNoTask() { ... }
@Test void testR7_limitTruncate() { ... }

// 优先级
@Test void testPR1_highest() { ... }  // 36
@Test void testPR2_lowest() { ... }   // 3
@Test void testPR3_medium() { ... }   // 16
@Test void testPR6_errorVsOverdue() { ... } // A=25 > B=22

// 挖空答案标准化
@Test void testN1_exactMatch() { ... }
@Test void testN2_fanToJian() { ... }      // 學而时习之 → 学而时习之
@Test void testN3_variant() { ... }        // 峯 → 峰
@Test void testN4_fullwidth() { ... }      // （全角括号） → (半角括号)
@Test void testN5_trimWhitespace() { ... } // 首尾空白去除
@Test void testN6_preservePunct() { ... }  // 全角标点→半角后两边一致，判对
@Test void testN7_zeroWidth() { ... }      // 首尾零宽字符被移除
@Test void testN10_fanVariantCombined() { ... } // 嶽麓書院説文解字 → 岳麓书院说文解字
@Test void testN12_bothEmpty() { ... }
@Test void testN15_closePunctMatch() { ... } // 关闭保留标点后匹配
@Test void testN17_customVariant() { ... }  // 峯→锋（自定义映射）
@Test void testN18_pureWhitespace() { ... } // 纯空白→空，匹配空标准
@Test void testN19_middleWhitespace() { ... } // 中间空白保留，判错
@Test void testN20_middleZeroWidth() { ... } // 中间零宽保留，判错
```

**优先级断言**：`assertEquals(36, result.getPriority())`（整数，直接比较）

---

## 七、功能验证编号（FR）汇总

| FR 编号 | 验证内容 | 涉及用例 |
|---|---|---|
| FR-01 | 幂等性：同一对象重复扫描不产生重复任务 | R2 |
| FR-02 | 优先级输出为整数（取整） | R1, R3, PR1-PR6 |
| FR-03 | 刷新只补不删 + 答题记录写入 recitation_attempts | R4, N1-N20 |

---

**文档结束**