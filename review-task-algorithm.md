# 模块二：复习任务生成与优先级排序算法

> 版本：v1.0
> 日期：2026-08-11
> 对应需求：B-05（扫描对象）、B-06（优先级排序）、B-07（手动刷新）、B-08（幂等去重）

---

## 0. 参数速查表

| 参数 | 默认值 | 范围 | 说明 |
|---|---|---|---|
| `[可配置] w1` | 1.0 | ≥0 | 逾期天数权重 |
| `[可配置] w2` | 4.0 | ≥0 | 错误权重权重 |
| `[可配置] w3` | 0.3 | ≥0 | 掌握度权重 |
| `[可配置] daily_task_limit` | 50 | ≥1 | 每日每用户任务生成上限 |
| `[可配置] object_types` | [word, mistake, knowledge_point, article_sentence, article] | — | 扫描的对象类型 |
| `[可配置] dedup_window` | pending | pending/today/all | 去重判定窗口 |

---

## 1. 任务生成扫描逻辑（B-05 / B-08）

### 1.1 解决什么问题

每天有大量知识点到期，但学生一天只能复习有限数量。系统需要：
1. **扫描**出今天及之前到期的知识点，生成复习任务
2. **去重**：同一知识点当天不能重复生成任务（幂等）
3. **排序**：按优先级从高到低排列，优先复习"最该复习"的
4. **限流**：每日生成任务数有上限，避免任务列表爆炸

### 1.2 扫描对象（B-05）

| 对象类型 | object_type 值 | 说明 |
|---|---|---|
| 词汇 | `word` | 单字、词语 |
| 错题 | `mistake` | 累计错误次数 > 0 的词汇/知识点 |
| 知识点 | `knowledge_point` | 语法点、文化常识等 |
| 句子 | `article_sentence` | 篇目中的句子（背诵用） |
| 篇目 | `article` | 完整篇章（背诵用） |

> **错题说明**：`mistake` 为独立扫描类型，对应 `user_word_progress` 中 `error_count > 0` 的记录。错题在扫描时优先于普通词汇（详见 2.4 示例计算）。

### 1.3 到期条件

扫描 `user_word_progress` 表，筛选满足以下**所有**条件的记录：

```
条件 1: user_id = 当前用户
条件 2: object_type IN [可配置] object_types
条件 3: due_at <= current_date         （到期日不晚于今天）
条件 4: last_reviewed_at IS NOT NULL    （非首次学习，首次学习不生成复习任务）
```

> **到期字段**：`due_at` 由模块一 `process_answer` 计算并写入 `user_word_progress`，表示下次应复习的时间点。

### 1.4 去重规则（B-08 幂等）

**核心原则**：同一 `(user_id, object_type, object_id)` 在去重窗口内不得重复生成任务。

| 去重窗口 | 含义 | 适用场景 |
|---|---|---|
| `pending`（默认） | 若该对象已有**待作答**任务（status=pending），跳过 | 严格去重，推荐 |
| `today` | 若该对象**今天**已生成过任务，跳过 | 允许昨天生成的未完成任务被今天重新生成 |
| `all` | 若该对象**历史**上生成过任务，跳过 | 最严格，一般不用 |

**幂等保障**：无论扫描执行多少次，结果一致。重复执行只补充尚未生成的新任务，不产生重复。【FR-01】

**去重查询伪代码**：

```
# 对于每个候选对象，检查是否已有 pending 任务
exists = SELECT 1 FROM review_tasks
         WHERE user_id = ?
           AND object_type = ?
           AND object_id = ?
           AND status = 'pending'   # dedup_window=pending
         LIMIT 1

if exists:
    跳过该对象（加入 skipped 列表）
else:
    生成新任务
```

---

## 2. 优先级排序公式（B-06）

### 2.1 公式

$$
\text{priority} = w_1 \times \text{overdue\_days} + w_2 \times \text{error\_weight} + w_3 \times (100 - \text{mastery})
$$

> priority 越大 → 越优先复习
> **输出为整数（取整）** 【FR-02】

### 2.2 变量说明与取值范围

| 变量 | 计算方式 | 取值范围 | 说明 |
|---|---|---|---|
| `overdue_days` | `max(0, current_date - due_at)` | 0 ～ ∞（实际 0-60） | 逾期天数，今天到期=0 |
| `error_weight` | `ln(1 + error_count)` | 0 ～ ∞（实际 0-5） | 错误次数的对数压缩，避免长尾 |
| `mastery` | 来自 `user_word_progress.mastery` | 0 ～ 100 | 当前掌握度 |

### 2.3 权重建议与量级平衡

> **设计原则**：三项贡献应处于同一量级，避免某一项压倒其他项。

| 项 | 变量范围 | 建议权重 | 贡献范围 | 占比 |
|---|---|---|---|---|
| 逾期天数 | 0-30 | `w1 = 1.0` | 0-30 | 均衡 |
| 错误权重 | 0-5 | `w2 = 4.0` | 0-20 | 均衡 |
| 100-掌握度 | 0-100 | `w3 = 0.3` | 0-30 | 均衡 |

**为什么 w3=0.3 而不是 3.0**：

若 `w3=3.0`，则 `w3×(100-mastery)` 范围为 0-300，远超其他项（0-30）。会导致掌握度差 1 分就差 3 分优先级，而逾期 1 天只差 1 分——逾期天数和错误权重几乎失去意义。

`w3=0.3` 时，掌握度项贡献 0-30，与逾期天数项（0-30）持平，各项均衡。

**错误权重为什么用对数**：

| error_count | raw_count | ln(1+count) |
|---|---|---|
| 0 | 0 | 0.00 |
| 1 | 1 | 0.69 |
| 3 | 3 | 1.39 |
| 5 | 5 | 1.79 |
| 10 | 10 | 2.40 |
| 50 | 50 | 3.93 |
| 100 | 100 | 4.62 |

用原始次数会让"错 100 次"的对象优先级远超"错 3 次"（33 倍），但对数压缩后只有 3.3 倍，更合理。

### 2.4 示例计算（输出取整）

#### 示例 1：高优先级（逾期久 + 错得多 + 掌握度低）

```
逾期天数 = 10
错误次数 = 5  → error_weight = ln(6) = 1.7918
掌握度   = 20 → (100 - 20) = 80

priority = 1.0 × 10   +  4.0 × 1.7918  +  0.3 × 80
         = 10         +  7.17           +  24
         = 41.17 → 取整 = 41
```

#### 示例 2：中优先级（刚逾期 + 错得少 + 掌握度中等）

```
逾期天数 = 3
错误次数 = 2  → error_weight = ln(3) = 1.0986
掌握度   = 55 → (100 - 55) = 45

priority = 1.0 × 3   +  4.0 × 1.0986  +  0.3 × 45
         = 3         +  4.39           +  13.5
         = 20.89 → 取整 = 21
```

#### 示例 3：低优先级（今天到期 + 没错过 + 掌握度高）

```
逾期天数 = 0
错误次数 = 0  → error_weight = ln(1) = 0
掌握度   = 85 → (100 - 85) = 15

priority = 1.0 × 0  +  4.0 × 0  +  0.3 × 15
         = 0        +  0         +  4.5
         = 4.50 → 取整 = 5
```

#### 三者排序

| 对象 | priority（原始） | priority（取整） | 排序 |
|---|---|---|---|
| 示例 1 | 41.17 | 41 | 1（最优先） |
| 示例 2 | 20.89 | 21 | 2 |
| 示例 3 | 4.50 | 5 | 3（最后） |

**符合直觉**：逾期久、错得多、掌握度低的对象排最前；刚到期、没错过、掌握度高的排最后。

---

## 3. 手动刷新规则（B-07）

### 3.1 核心原则

| 原则 | 说明 |
|---|---|
| **只补不删** | 刷新只生成新的到期任务，**不删除**已生成的任务（即使该任务已过期）【FR-03】 |
| **不绕过到期** | 刷新不会提前生成未到期对象的任务，只处理 `due_at <= today` 的对象 |
| **幂等** | 同一天多次刷新，结果一致，不产生重复任务 |

### 3.2 刷新 vs 每日定时扫描

| 场景 | 触发时机 | 行为 |
|---|---|---|
| 每日定时扫描 | 每天凌晨 02:00（建议） | 扫描所有到期对象，生成任务 |
| 手动刷新 | 学生/老师主动点击"刷新" | 扫描所有到期对象，补充尚未生成的任务 |

两者使用**同一个**生成函数 `generate_review_tasks`，区别仅在于触发时机。手动刷新不会做任何"额外"操作，只是重新跑一遍扫描。

### 3.3 为什么不删除已生成任务

- 学生可能已经计划了今天的复习列表，删除会打乱计划
- 已生成的任务可能正在被学生作答，删除会导致数据不一致
- 过期任务由学生主动跳过或系统在结算时标记为"已过期"，不是刷新时删除

---

## 4. 完整流程伪代码

### 4.1 主函数：`generate_review_tasks`

```python
import math
from datetime import date

def generate_review_tasks(
    # ========== 输入参数 ==========
    user_id: str,                 # 用户标识
    current_date: date,           # 今天
) -> dict:
    """
    生成复习任务（含幂等保障）
    返回: { generated: [...], skipped: [...], total_generated: int }
    """
    # ========== 可配置参数 ==========
    W1               = 1.0                                             # [可配置] 逾期天数权重
    W2               = 4.0                                             # [可配置] 错误权重权重
    W3               = 0.3                                             # [可配置] 掌握度权重
    DAILY_TASK_LIMIT = 50                                              # [可配置] 每日任务上限
    OBJECT_TYPES     = ["word", "mistake", "knowledge_point", "article_sentence", "article"]  # [可配置]
    DEDUP_WINDOW     = "pending"                                       # [可配置] pending/today/all

    # ========== 1) 扫描到期对象 ==========
    # 查询 user_word_progress 表
    candidates = query(
        "SELECT user_id, object_type, object_id, due_at, "
        "       error_count, mastery "
        "FROM user_word_progress "
        "WHERE user_id = ? "              # 条件1: 当前用户
        "  AND object_type IN ? "         # 条件2: 扫描对象类型
        "  AND due_at <= ? "              # 条件3: 到期
        "  AND last_reviewed_at IS NOT NULL",  # 条件4: 非首次学习
        user_id, OBJECT_TYPES, current_date
    )

    # ========== 2) 去重 + 优先级计算 ==========
    generated = []   # 新生成的任务列表
    skipped   = []   # 因去重跳过的对象列表

    for obj in candidates:
        # --- 2a. 去重检查（幂等保障）---
        if has_existing_task(user_id, obj.object_type, obj.object_id, DEDUP_WINDOW):
            skipped.append(obj)
            continue   # 已有 pending 任务，跳过

        # --- 2b. 计算优先级 ---
        overdue_days = max(0, (current_date - obj.due_at).days)
        error_weight = math.log(1 + obj.error_count)   # ln(1+error_count)
        mastery_gap  = 100 - obj.mastery

        priority_raw = (W1 * overdue_days
                      + W2 * error_weight
                      + W3 * mastery_gap)
        priority = round(priority_raw)   # 四舍五入取整【FR-02】

        # --- 2c. 构造任务对象 ---
        task = {
            "task_id":      generate_uuid(),
            "user_id":      user_id,
            "object_type":  obj.object_type,
            "object_id":    obj.object_id,
            "priority":     priority,
            "due_at":       obj.due_at,
            "status":       "pending",
            "created_at":   current_date,
        }
        generated.append(task)

    # ========== 3) 按优先级降序排序 ==========
    generated.sort(key=lambda t: t["priority"], reverse=True)

    # ========== 4) 截断到每日上限 ==========
    if len(generated) > DAILY_TASK_LIMIT:
        generated = generated[:DAILY_TASK_LIMIT]

    # ========== 5) 批量写入 review_tasks 表 ==========
    if generated:
        batch_insert("review_tasks", generated)

    return {
        "generated":       generated,
        "skipped":         skipped,
        "total_generated": len(generated),
    }
```

### 4.2 去重检查子函数：`has_existing_task`

```python
def has_existing_task(
    user_id: str,
    object_type: str,
    object_id: str,
    dedup_window: str,
) -> bool:
    """
    检查该对象是否已有任务（根据去重窗口）
    返回: True=已存在（跳过），False=可生成
    """
    if dedup_window == "pending":
        # 默认：已有未完成（pending）任务则跳过
        count = query(
            "SELECT COUNT(*) FROM review_tasks "
            "WHERE user_id = ? AND object_type = ? AND object_id = ? "
            "  AND status = 'pending'",
            user_id, object_type, object_id
        )
    elif dedup_window == "today":
        # 当天已生成过则跳过
        count = query(
            "SELECT COUNT(*) FROM review_tasks "
            "WHERE user_id = ? AND object_type = ? AND object_id = ? "
            "  AND created_at = CURRENT_DATE",
            user_id, object_type, object_id
        )
    else:  # "all"
        # 历史上生成过则跳过
        count = query(
            "SELECT COUNT(*) FROM review_tasks "
            "WHERE user_id = ? AND object_type = ? AND object_id = ?",
            user_id, object_type, object_id
        )

    return count > 0
```

### 4.3 流程图

```
generate_review_tasks(user_id, today)
        │
        ▼
┌───────────────────────────────────┐
│ 1. 扫描 user_word_progress        │
│    WHERE due_at <= today           │
│    AND last_reviewed_at IS NOT NULL│
└───────────────┬───────────────────┘
                │
                ▼
        ┌───────────────┐
        │ 遍历每个候选对象│
        └───────┬───────┘
                │
        ┌───────▼────────┐
        │ 2a. 去重检查？   │──yes──→ 加入 skipped，跳过
        └───────┬────────┘
               no
                │
        ┌───────▼────────┐
        │ 2b. 计算优先级   │
        │ priority = ...  │
        │   取整           │
        └───────┬────────┘
                │
        ┌───────▼────────┐
        │ 2c. 构造任务对象 │
        └───────┬────────┘
                │
        ┌───────▼────────┐
        │ 加入 generated  │
        └───────┬────────┘
                │
        （遍历结束）
                │
        ┌───────▼────────┐
        │ 3. 按 priority  │
        │    降序排序      │
        └───────┬────────┘
                │
        ┌───────▼────────┐
        │ 4. 截断到上限    │
        │    (50条)       │
        └───────┬────────┘
                │
        ┌───────▼────────┐
        │ 5. 批量写入     │
        │    review_tasks │
        └────────────────┘
```

---

## 5. 边界用例测试矩阵（供 C 同学写单元测试）

> 约定：`w1=1.0, w2=4.0, w3=0.3`，`daily_task_limit=50`，`dedup_window=pending`

### 5.1 优先级计算

| # | 逾期天数 | error_count | mastery | priority（原始） | priority（取整） | 说明 |
|---|---|---|---|---|---|---|
| P1 | 0 | 0 | 100 | 0.00 | 0 | 全满状态，最低优先级 |
| P2 | 0 | 0 | 85 | 4.50 | 5 | 今天到期，掌握度高 |
| P3 | 3 | 2 | 55 | 20.89 | 21 | 中等 |
| P4 | 10 | 5 | 20 | 41.17 | 41 | 高优先级 |
| P5 | 30 | 10 | 10 | 66.59 | 67 | 极端高优先级 |
| P6 | 0 | 100 | 50 | 33.46 | 33 | 错很多但今天才到期 |

**验算**：

- P3：`1.0×3 + 4.0×ln(3) + 0.3×45 = 3 + 4×1.0986 + 13.5 = 3 + 4.39 + 13.5 = 20.89 → 取整 21`
- P4：`1.0×10 + 4.0×ln(6) + 0.3×80 = 10 + 4×1.7918 + 24 = 10 + 7.17 + 24 = 41.17 → 取整 41`
- P5：`1.0×30 + 4.0×ln(11) + 0.3×90 = 30 + 4×2.3979 + 27 = 30 + 9.59 + 27 = 66.59 → 取整 67`
- P6：`1.0×0 + 4.0×ln(101) + 0.3×50 = 0 + 4×4.6151 + 15 = 0 + 18.46 + 15 = 33.46 → 取整 33`

### 5.2 去重与幂等

| # | 场景 | 已有任务 | 执行结果 |
|---|---|---|---|
| D1 | 首次扫描 | 无 | 生成新任务 |
| D2 | 同日再次扫描 | 有 pending 任务 | 跳过（skipped） |
| D3 | 次日再次扫描 | 有 pending 任务 | 跳过（skipped） |
| D4 | 任务已完成(done) | 有 done 任务 | 生成新任务（done 不算 pending，不阻止重新生成；但实际 done 后 due_at > today，不会被扫描到） |
| D5 | 任务已取消(cancelled) | 有 cancelled 任务 | 生成新任务（cancelled 不计入去重） |

### 5.3 到期条件

| # | due_at | last_reviewed_at | 是否扫描 | 说明 |
|---|---|---|---|---|
| T1 | 昨天 | 有 | ✅ 扫描 | 已逾期 |
| T2 | 今天 | 有 | ✅ 扫描 | 今天到期 |
| T3 | 明天 | 有 | ❌ 跳过 | 未到期 |
| T4 | 昨天 | NULL | ❌ 跳过 | 首次学习不生成复习任务 |

### 5.4 限流

| # | 候选数 | daily_task_limit | 生成数 | 说明 |
|---|---|---|---|---|
| L1 | 30 | 50 | 30 | 未达上限，全部生成 |
| L2 | 50 | 50 | 50 | 刚好达上限 |
| L3 | 80 | 50 | 50 | 超上限，按优先级截断前 50 |
| L4 | 0 | 50 | 0 | 无到期对象 |

---

## 6. Java 翻译对照（写给 C 同学）

| 伪代码（Python 风格） | Java 等价写法 |
|---|---|
| `math.log(1 + x)` | `Math.log(1 + x)` （自然对数 ln） |
| `max(0, a)` | `Math.max(0, a)` |
| `(current_date - due_at).days` | `ChronoUnit.DAYS.between(dueAt, currentDate)` |
| `round(priority_raw)` | `Math.round(priorityRaw)` （四舍五入，返回 long） |
| `sort(key=lambda, reverse=True)` | `list.sort(Comparator.comparingInt(Task::getPriority).reversed())` |
| `generate_uuid()` | `UUID.randomUUID().toString()` |
| `query(...)` / `batch_insert(...)` | 用 MyBatis/JdbcTemplate 实现 |
| `list[:n]` 截断 | `list.subList(0, Math.min(n, list.size()))` |

**类型约定（Java 实现建议）：**

```java
// review_tasks 表对应实体
class ReviewTask {
    String  taskId;
    String  userId;
    String  objectType;
    String  objectId;
    Integer priority;      // 整数（取整）
    LocalDate dueAt;
    String  status;        // pending / done / cancelled
    LocalDate createdAt;
}

// user_word_progress 查询结果
class Candidate {
    String  userId;
    String  objectType;
    String  objectId;
    LocalDate dueAt;
    Integer errorCount;
    Double  mastery;
}
```

---

## 7. 参数调参建议

| 调参方向 | 操作 | 预期效果 |
|---|---|---|
| 逾期项太弱 | `w1` 从 1.0 → 2.0 | 逾期对象更快排到前面 |
| 错误项太弱 | `w2` 从 4.0 → 6.0 | 错得多的对象更优先 |
| 掌握度项太强 | `w3` 从 0.3 → 0.1 | 掌握度差距对排序影响减小 |
| 任务太少 | `daily_task_limit` 从 50 → 100 | 学生每天可复习更多 |
| 去重太严 | `dedup_window` 从 pending → today | 允许跨天重新生成（一般不建议） |

---

## 8. 功能验证编号（FR）

| FR 编号 | 验证内容 | 对应章节 |
|---|---|---|
| FR-01 | 幂等性：同一对象重复扫描不产生重复任务 | §1.4 去重规则、§4.2 has_existing_task |
| FR-02 | 优先级输出为整数（取整） | §2.1 公式、§5.1 测试矩阵 |
| FR-03 | 刷新只补不删，不删除已生成任务 | §3.1 核心原则、§3.3 为什么不删除 |

---

**文档结束**