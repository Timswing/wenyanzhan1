# 模块一：掌握度计算与间隔复习算法（SM-2 改进版）

> 版本：v1.0
> 日期：2026-08-11
> 状态：已确认，可进入实现

---

## 0. 参数速查表

| 参数 | 默认值 | 范围 | 说明 |
|---|---|---|---|
| `[可配置] DEFAULT_MASTERY` | 20 | 0–100 | 首次学习默认掌握度 |
| `[可配置] intervals` | [1, 2, 4, 7, 15, 30] | int[] | 复习间隔表（天） |
| `[可配置] rollback_steps` | 2 | 1–2 | 答错后间隔回退档数 |
| `[可配置] base_gain` | 8 | >0 | 答对基础增益（掌握度分值） |
| `[可配置] base_loss` | 10 | >0 | 答错基础降幅（掌握度分值） |
| `[可配置] time_decay_per_day` | 0.5 | ≥0 | 每天逾期衰减值（掌握度/天） |
| `[可配置] weak_error_threshold` | 3 | ≥1 | 薄弱触发：累计错误阈值 |
| `[可配置] weak_mastery_threshold` | 30 | 0–100 | 薄弱触发：掌握度阈值 |
| `[可配置] weak_release_threshold` | 50 | 0–100 | 薄弱解除：掌握度阈值 |

---

## 1. 掌握度计算公式

### 1.1 总体流程

```
本次答题结果 (is_correct)
        │
        ├─→ 首次学习？ ──yes──→ mastery = DEFAULT_MASTERY (20)，跳过计算
        │                          │
        no                       │
        │                          │
        ▼                          │
  时间衰减（如逾期）               │
        │                          │
        ▼                          │
  答对 or 答错                     │
   ┌────┴────┐                    │
   ▼         ▼                    │
  提升公式   降低公式              │
   └────┬────┘                    │
        │                         │
        ▼                         ▼
  clamp [0, 100] ◄────────────────┘
        │
        ▼
  new_mastery
```

### 1.2 时间衰减（答题前先扣）

如果距上次复习超过预期间隔，先扣掌握度（模拟遗忘）：

```
expected_days = intervals[current_interval_index]
overdue_days   = max(0, days_since_last − expected_days)

time_decay = overdue_days × [可配置] time_decay_per_day

mastery_after_decay = max(0, mastery − time_decay)
```

| 场景 | 举例 | 衰减 |
|---|---|---|
| 按时复习 | 预期 2 天，实际 1.5 天 | 0 分 |
| 逾期 10 天 | 预期 4 天，实际 14 天 | 10 × 0.5 = **扣 5 分** |
| 逾期 60 天 | 预期 30 天，实际 90 天 | 60 × 0.5 = **扣 30 分** |

### 1.3 答对公式

```
gain = [可配置] base_gain
     × (difficulty / 3)           ← 难度权重：难度越高 → 提升越大
     × (1 + log2(streak + 1))     ← 连对奖励：连对越多 → 提升越大

new_mastery = min(100, mastery_after_decay + gain)
```

**逐项解释：**

| 因子 | 含义 | 举例 |
|---|---|---|
| `base_gain = 8` | 基础分，难度 3、连对 0 时答对刚好 +8 | 难度 3 + 连对 0 → **8 分** |
| `difficulty / 3` | 难度 1=0.33、难度 3=1.0、难度 5≈1.67 | 难度 5 + 连对 0 → 8×1.67≈**13 分** |
| `1 + log2(streak+1)` | 连对 0=1.0、连对 3≈3.0、连对 7≈4.0 | 难度 3 + 连对 3 → 8×1×3≈**24 分** |

**典型场景收益表：**

| 难度 | 连对次数 | 连对权重 | 难度权重 | 最终增益 |
|---|---|---|---|---|
| 1（简单） | 0 | 1.00 | 0.33 | ≈ 3 分 |
| 1 | 3 | 3.00 | 0.33 | ≈ 8 分 |
| 3（中等） | 0 | 1.00 | 1.00 | ≈ 8 分 |
| 3 | 3 | 3.00 | 1.00 | ≈ 24 分 |
| 5（困难） | 0 | 1.00 | 1.67 | ≈ 13 分 |
| 5 | 3 | 3.00 | 1.67 | ≈ 40 分 |

### 1.4 答错公式

```
loss = [可配置] base_loss
     × ((6 − difficulty) / 3)    ← 难度权重：难度越高 → 扣得越少

new_mastery = max(0, mastery_after_decay − loss)
```

**逐项解释：**

| 因子 | 含义 | 举例 |
|---|---|---|
| `base_loss = 10` | 基础扣分，难度 3 时刚好 -10 | 难度 3 → **扣 10 分** |
| `(6−difficulty)/3` | 难度 1≈1.67、难度 3=1.0、难度 5=0.33 | 难度 5 → 10×0.33≈**扣 3 分**（难题错了可原谅） |

**典型场景损失表：**

| 难度 | 损失权重 | 最终扣分 |
|---|---|---|
| 1（简单） | 1.67 | ≈ 17 分 |
| 2 | 1.33 | ≈ 13 分 |
| 3（中等） | 1.00 | = 10 分 |
| 4 | 0.67 | ≈ 7 分 |
| 5（困难） | 0.33 | ≈ 3 分 |

### 1.5 同步更新 streak 和 error_count

| 事件 | new_streak | new_error_count |
|---|---|---|
| 答对 | `streak + 1` | `error_count`（不变） |
| 答错 | `max(0, streak − 1)`（减 1，不小于 0） | `error_count + 1` |

### 1.6 严格数学定义

> 本节用形式化符号集中呈现掌握度计算模型，便于实现与测试。

#### 1.6.1 符号表

| 符号 | 类型 | 含义 |
|---|---|---|
| $d \in \{1,2,3,4,5\}$ | int | 题目难度 |
| $s \in \mathbb{N}_0$ | int | 答题前连续正确次数 |
| $e \in \mathbb{N}_0$ | int | 答题前累计错误次数 |
| $\Delta t \in \mathbb{N}_0$ | int | 距上次复习天数 |
| $m \in [0, 100]$ | float | 答题前掌握度 |
| $i \in \{0,...,L-1\}$ | int | 当前间隔索引 |
| $L = \|\text{intervals}\|$ | int | 间隔表长度 |
| $\text{iv}[i]$ | int | 第 $i$ 档间隔天数 |
| $c \in \{0, 1\}$ | bool | 本次是否答对 |
| $f \in \{0, 1\}$ | bool | 是否首次学习 |

#### 1.6.2 首次学习

$$
f = 1 \;\Longrightarrow\; m' = M_0,\; s' = 0,\; e' = 0
$$

其中 $M_0$ = `[可配置] DEFAULT_MASTERY` = 20。

#### 1.6.3 时间衰减（答题前先扣）

预期复习窗口：$\tau = \text{iv}[i]$

逾期天数：$o = \max(0,\; \Delta t - \tau)$

衰减量：$\delta = o \cdot \alpha$，其中 $\alpha$ = `[可配置] time_decay_per_day` = 0.5

衰减后掌握度：

$$
\tilde{m} = \max(0,\; m - \delta)
$$

#### 1.6.4 答对提升

难度权重：$w_d^+ = \dfrac{d}{3}$

连对奖励权重：$w_s^+ = 1 + \log_2(s + 1)$

增益量：$g = G \cdot w_d^+ \cdot w_s^+$，其中 $G$ = `[可配置] base_gain` = 8

新掌握度（含 clamp）：

$$
m' = \min(100,\; \tilde{m} + g)
$$

#### 1.6.5 答错降低

反向难度权重：$w_d^- = \dfrac{6 - d}{3}$

损失量：$\ell = \Lambda \cdot w_d^-$，其中 $\Lambda$ = `[可配置] base_loss` = 10

新掌握度（含 clamp）：

$$
m' = \max(0,\; \tilde{m} - \ell)
$$

#### 1.6.6 状态同步

$$
s' = \begin{cases} s + 1, & c = 1 \\ \max(0,\; s - 1), & c = 0 \end{cases}
\qquad
e' = \begin{cases} e, & c = 1 \\ e + 1, & c = 0 \end{cases}
$$

#### 1.6.7 统一表达式

把上述合并成一个分段函数（非首次学习情况）：

$$
m' = \begin{cases}
\min\!\big(100,\; \tilde{m} + G \cdot \tfrac{d}{3} \cdot (1 + \log_2(s+1))\big), & c = 1 \\[6pt]
\max\!\big(0,\; \tilde{m} - \Lambda \cdot \tfrac{6-d}{3}\big), & c = 0
\end{cases}
$$

其中 $\tilde{m} = \max\!\big(0,\; m - \alpha \cdot \max(0, \Delta t - \text{iv}[i])\big)$。

#### 1.6.8 性质校验

| 性质 | 公式验证 |
|---|---|
| 掌握度有界 | $m' \in [0, 100]$（由 min/max clamp 保证） |
| 答对单调非降 | $g \geq 0 \;\Rightarrow\; m' \geq \tilde{m}$ |
| 答错单调非增 | $\ell \geq 0 \;\Rightarrow\; m' \leq \tilde{m}$ |
| 难度对答对正向 | $\partial g / \partial d > 0$ |
| 难度对答错负向 | $\partial \ell / \partial d < 0$（难题扣得少） |
| 连对有递增奖励 | $\partial g / \partial s > 0$（对数增长，不爆炸） |
| 衰减不超额 | $\tilde{m} \geq 0$（clamp 保护） |

#### 1.6.9 自洽性证明（正确必升、错误必降）

> 本节证明：在**非边界情况**下，答对一定使掌握度上升，答错一定使掌握度下降。边界情况在 §1.6.10 单独声明。

**引理 1（增益严格为正）**：对任意合法输入 $d \in \{1,2,3,4,5\}, s \in \mathbb{N}_0$，有 $g > 0$。

证明：

$$
g = G \cdot \underbrace{\frac{d}{3}}_{w_d^+} \cdot \underbrace{(1 + \log_2(s+1))}_{w_s^+}
$$

- $G = 8 > 0$（`[可配置] base_gain`）
- $d \geq 1 \;\Rightarrow\; w_d^+ = d/3 \geq 1/3 > 0$
- $s \geq 0 \;\Rightarrow\; s+1 \geq 1 \;\Rightarrow\; \log_2(s+1) \geq 0 \;\Rightarrow\; w_s^+ \geq 1 > 0$

三因子均严格为正，故 $g > 0$。$\blacksquare$

**引理 2（损失严格为正）**：对任意合法输入 $d \in \{1,2,3,4,5\}$，有 $\ell > 0$。

证明：

$$
\ell = \Lambda \cdot \underbrace{\frac{6-d}{3}}_{w_d^-}
$$

- $\Lambda = 10 > 0$（`[可配置] base_loss`）
- $d \leq 5 \;\Rightarrow\; 6-d \geq 1 \;\Rightarrow\; w_d^- \geq 1/3 > 0$

两因子均严格为正，故 $\ell > 0$。$\blacksquare$

**定理（自洽性）**：若 $\tilde{m} \in (0, 100)$（非边界），则

$$
c = 1 \;\Longrightarrow\; m' > \tilde{m}, \qquad c = 0 \;\Longrightarrow\; m' < \tilde{m}
$$

证明（答对情形，答错同理）：

由引理 1，$g > 0$。又 $\tilde{m} < 100$，故 $\tilde{m} + g > \tilde{m}$。

- 若 $\tilde{m} + g \leq 100$，则 $m' = \tilde{m} + g > \tilde{m}$。
- 若 $\tilde{m} + g > 100$，则 $m' = 100 > \tilde{m}$（因 $\tilde{m} < 100$）。

两种情况均有 $m' > \tilde{m}$。$\blacksquare$

#### 1.6.10 边界声明

自洽性定理在 $\tilde{m} \in \{0, 100\}$ 时不成立，属预期行为：

| 边界 | 输入 | 输出 | 含义 |
|---|---|---|---|
| 已封顶 + 答对 | $\tilde{m} = 100$，$c=1$ | $m' = 100$ | 已达上限，无法再升（保持封顶） |
| 已触底 + 答错 | $\tilde{m} = 0$，$c=0$ | $m' = 0$ | 已达下限，无法再降（保持触底） |
| 已封顶 + 答错 | $\tilde{m} = 100$，$c=0$ | $m' = 100 - \ell < 100$ | 从封顶下滑，正常下降 |
| 已触底 + 答对 | $\tilde{m} = 0$，$c=1$ | $m' = g > 0$ | 从触底回升，正常上升 |

**实现要求**：`calc_mastery` 不得对"已封顶答对"或"已触底答错"做特殊短路，必须走完衰减→升降→clamp 的完整流程，以保证后两种边界（封顶答错、触底答对）能正常变化。

---

## 2. 复习间隔调度逻辑

### 2.1 间隔表

```
[可配置] intervals = [1, 2, 4, 7, 15, 30]   （单位：天）
   index:        0  1  2  3   4   5
```

### 2.2 调度规则

| 事件 | new_interval_index 计算 | 说明 |
|---|---|---|
| **首次学习** | `0` | 第 1 档，1 天后复习 |
| **答对** | `min(current_index + 1, len(intervals) − 1)` | 前进 1 档，最高 30 天 |
| **答错** | `max(current_index − [可配置] rollback_steps, 0)` | 默认回退 2 档，最低 1 天 |

**最高档答对的处理：**

```
if current_index == len(intervals) − 1:   # 已在第 5 档（30 天）
    if is_correct:
        new_interval_index = 5            # 保持第 5 档（30 天）
        # 即：连续答对，每次都重新安排 30 天后复习
```

> 不需要再增长的理由：间隔超过 30 天后，学生已形成长期记忆，30 天循环复习足够巩固。

**间隔回退举例：**

| 当前档位（间隔） | 答对后 | 答错后（回退 2 档） |
|---|---|---|
| 0（1 天） | 1（2 天） | 0（1 天） |
| 1（2 天） | 2（4 天） | 0（1 天） |
| 2（4 天） | 3（7 天） | 0（1 天） |
| 3（7 天） | 4（15 天） | 1（2 天） |
| 4（15 天） | 5（30 天） | 2（4 天） |
| 5（30 天） | 5（30 天） | 3（7 天） |

### 2.3 到期日计算

```
next_interval_days = intervals[new_interval_index]
due_at = today + next_interval_days
```

---

## 3. 薄弱标识判定规则

### 3.1 状态机

```
                4b 触发: e' ≥ 3 或 m' < 30
        ┌────────────────────────────────────┐
        │                                    ▼
┌──────────────────┐                  ┌──────────────────┐
│  is_weak = false │                  │  is_weak = true  │
│    (非薄弱)      │                  │     (薄弱)       │
└──────────────────┘                  └──────────────────┘
        ▲                                    │
        │ 4a 解除: m' ≥ 50                   │
        │   + error_count = 0（重置）         │
        └────────────────────────────────────┘

状态保持规则（4c）：
  - false 且未触发 → 保持 false
  - true  且未解除 且未触发 → 保持 true
  - true  且未解除 且触发 → 保持 true
```

> **判定顺序：先解除后触发（方案B）**。每次答题后先检查是否可解除薄弱，若可解除则同时重置 `error_count`；否则再检查触发条件。

### 3.2 判定逻辑（每次答题后执行）

```
# 4a. 解除（先判：当前薄弱且掌握度达标 → 解除 + 重置错误计数）
if current_is_weak AND new_mastery >= weak_release_threshold:
    is_weak         = false
    new_error_count = 0   # 重置，避免解除后立即再次触发

# 4b. 触发（后判：未解除时，满足任一条件 → 标记薄弱）
elif new_error_count >= weak_error_threshold  OR  new_mastery < weak_mastery_threshold:
    is_weak = true

# 4c. 状态保持（既未解除也未触发 → 保持现状）
else:
    is_weak = current_is_weak
```

**为何解除时要重置 `error_count`**：`error_count` 平时只增不减（答对不变、答错 +1）。若解除时不重置，则一旦累计错误达 3，每次答题都会在 4b 被再次触发，薄弱标识会被永久锁定，解除条件 `mastery ≥ 50` 形同虚设。重置后形成合理循环：**努力回升 → 解除 → 重新积累错误 → 可能再触发**。

### 3.3 边界情况

| 边界场景 | 当前值 | 事件 | 结果 |
|---|---|---|---|
| 刚到 30 就错 | mastery=30, d=5 | 答错，ℓ=10×(1/3)≈3.33，mastery→26.67 | is_weak = true（m'<30 触发） |
| 刚到 50 就错 | mastery=50, is_weak=true, d=3 | 答错，ℓ=10×1=10，mastery→40 | is_weak 仍为 true（4a 需 m'≥50，m'=40<50 不解除） |
| 错误次数卡阈值 | error_count=3, is_weak=true | 答对 3 次，mastery→60 | 4a 先解除（m'≥50）→ is_weak=false，**error_count 重置为 0** |
| 同时满足触发+解除 | mastery 原本 29，is_weak=true，这轮答对涨到 52 | 4a 先解除（m'≥50）→ is_weak=false，error_count 重置。不会进入 4b 触发分支 |
| 解除后又答错 | 刚解除（is_weak=false, error_count=0） | 答错，mastery→45, error_count→1 | 4a 不解除（当前非薄弱）；4b 不触发（e'=1<3 且 m'=45≥30）；保持 false |

---

## 4. 伪代码

### 4.0 掌握度计算子函数：`calc_mastery`

> 本函数只负责掌握度计算（含时间衰减、答对/答错升降、streak/error 同步），不涉及间隔调度和薄弱判定。间隔与薄弱在主函数 `process_answer` 中调用。

```python
import math

def calc_mastery(
    # ========== 输入参数 ==========
    difficulty: int,              # d ∈ {1..5} 题目难度
    streak: int,                  # s ≥ 0 答题前连续正确次数
    error_count: int,             # e ≥ 0 答题前累计错误次数
    days_since_last: int,         # Δt ≥ 0 距上次复习天数
    mastery: float,               # m ∈ [0,100] 答题前掌握度
    current_interval_index: int,  # i ∈ {0..L-1} 当前间隔索引
    is_correct: bool,             # c ∈ {0,1} 本次是否答对
    is_first_learn: bool,         # f ∈ {0,1} 是否首次学习
) -> dict:
    """
    掌握度计算模型（对应 §1.6 数学定义）
    返回: { new_mastery, new_streak, new_error_count, time_decay_applied }
    """
    # ========== 可配置参数 ==========
    DEFAULT_MASTERY    = 20              # [可配置] M₀ 首次学习默认掌握度
    INTERVALS          = [1,2,4,7,15,30] # [可配置] iv 间隔表（天）
    BASE_GAIN          = 8               # [可配置] G  答对基础增益
    BASE_LOSS          = 10              # [可配置] Λ  答错基础降幅
    TIME_DECAY_PER_DAY = 0.5             # [可配置] α  每天逾期衰减

    # ========== 1) 首次学习：直接置默认值，跳过后续计算 ==========
    if is_first_learn:
        return {
            "new_mastery":         float(DEFAULT_MASTERY),
            "new_streak":          0,
            "new_error_count":     0,
            "time_decay_applied":  0.0,
        }

    # ========== 2) 时间衰减（§1.6.3）==========
    # τ = iv[i]：当前档位对应的预期复习窗口
    expected_days = INTERVALS[current_interval_index]
    # o = max(0, Δt − τ)
    overdue_days  = max(0, days_since_last - expected_days)
    # δ = o · α
    time_decay    = overdue_days * TIME_DECAY_PER_DAY
    # m̃ = max(0, m − δ)
    mastery_after_decay = max(0.0, mastery - time_decay)

    # ========== 3) 答对/答错升降（§1.6.4 / §1.6.5）==========
    if is_correct:
        # 答对：g = G · (d/3) · (1 + log₂(s+1))
        gain_difficulty_weight = difficulty / 3.0
        gain_streak_weight     = 1.0 + math.log2(streak + 1)
        gain                   = BASE_GAIN * gain_difficulty_weight * gain_streak_weight
        # m' = min(100, m̃ + g)
        new_mastery = min(100.0, mastery_after_decay + gain)
        # 状态同步（§1.6.6）
        new_streak       = streak + 1
        new_error_count  = error_count      # 不变
    else:
        # 答错：ℓ = Λ · ((6−d)/3)
        loss_difficulty_weight = (6.0 - difficulty) / 3.0
        loss                   = BASE_LOSS * loss_difficulty_weight
        # m' = max(0, m̃ − ℓ)
        new_mastery = max(0.0, mastery_after_decay - loss)
        # 状态同步（§1.6.6）：streak 减 1 不小于 0；error_count +1
        new_streak       = max(0, streak - 1)
        new_error_count  = error_count + 1

    # ========== 4) 返回 ==========
    return {
        "new_mastery":         round(new_mastery, 2),
        "new_streak":          new_streak,
        "new_error_count":     new_error_count,
        "time_decay_applied":  round(time_decay, 2),
    }
```

**子函数说明：**

| 设计点 | 说明 |
|---|---|
| 单一职责 | 只算掌握度 + streak + error_count，不算间隔/薄弱 |
| 纯函数 | 无副作用，相同输入永远得到相同输出，便于单元测试 |
| 显式返回 `time_decay_applied` | 便于审计与前端展示"因逾期扣除 X 分" |
| 首次学习短路 | 不走衰减和升降逻辑，直接返回默认值 |
| 数学符号对照 | 注释中标注了 $d, s, e, \Delta t, m, \tau, o, \delta, \tilde{m}, g, \ell, m'$，与 §1.6 一一对应 |

**Java 翻译对照（写给 C 同学）：**

| 伪代码（Python 风格） | Java 等价写法 |
|---|---|
| `math.log2(x)` | `Math.log(x) / Math.log(2)` （或预定义常量 `LN2`） |
| `max(a, b)` / `min(a, b)` | `Math.max(a, b)` / `Math.min(a, b)` |
| `round(x, 2)` | `BigDecimal.valueOf(x).setScale(2, RoundingMode.HALF_UP).doubleValue()` |
| `dict` 返回 | 定义 `class MasteryResult { double newMastery; int newStreak; int newErrorCount; double timeDecayApplied; }` |
| `bool` | `boolean` |
| `today + next_interval_days` | `LocalDate.now().plusDays(nextIntervalDays)` |
| `int / 3.0` | 注意浮点除：`d / 3.0`（`d` 是 `int`，结果 `double`） |
| 字符串拼接 `"a" + str(x) + "b"` | `String.format("a%d次>=%d", x, threshold)` 或 `"a" + x + "b"` |

**类型约定（Java 实现建议）：**

```java
// 掌握度用 double，保留 2 位小数
double mastery;
// streak / error_count / interval_index 用 int
int streak, errorCount, intervalIndex;
// 天数用 int
int daysSinceLast;
// 难度用 int（1-5），参与运算时转 double
int difficulty;
```

### 4.1 主函数：`process_answer`

```python
def process_answer(
    # ========== 输入参数 ==========
    difficulty: int,              # 题目难度，1-5
    streak: int,                  # 当前连续正确次数
    error_count: int,             # 累计错误次数
    days_since_last: int,         # 距上次复习天数
    mastery: float,               # 当前掌握度 (0-100)
    current_interval_index: int,  # 当前间隔索引 (0-based)
    current_is_weak: bool,        # 当前薄弱标识
    is_correct: bool,             # 本次答题结果
    is_first_learn: bool,         # 是否首次学习
) -> dict:
    """
    返回: {
        new_mastery, new_streak, new_error_count,
        new_interval_index, next_interval_days, due_at,
        is_weak, weak_reason, time_decay_applied
    }
    """
    # ========== 可配置参数（间隔与薄弱相关） ==========
    INTERVALS              = [1,2,4,7,15,30] # [可配置] 间隔表（天）
    ROLLBACK_STEPS         = 2               # [可配置] 答错后回退档数
    WEAK_ERROR_THRESHOLD   = 3               # [可配置] 薄弱触发：累计错误数
    WEAK_MASTERY_THRESHOLD = 30              # [可配置] 薄弱触发：掌握度
    WEAK_RELEASE_THRESHOLD = 50              # [可配置] 薄弱解除：掌握度

    # ========== 1) 调用 calc_mastery 计算掌握度 ==========
    r = calc_mastery(
        difficulty             = difficulty,
        streak                 = streak,
        error_count            = error_count,
        days_since_last        = days_since_last,
        mastery                = mastery,
        current_interval_index = current_interval_index,
        is_correct             = is_correct,
        is_first_learn         = is_first_learn,
    )
    new_mastery         = r["new_mastery"]
    new_streak          = r["new_streak"]
    new_error_count     = r["new_error_count"]
    time_decay_applied  = r["time_decay_applied"]

    # ========== 2) 首次学习的间隔与薄弱特殊处理 ==========
    if is_first_learn:
        new_interval_index = 0
        is_weak            = False
        weak_reason        = ""
        next_interval_days = INTERVALS[0]
        due_at             = today + next_interval_days
        return {
            "new_mastery":         new_mastery,
            "new_streak":          new_streak,
            "new_error_count":     new_error_count,
            "new_interval_index":  new_interval_index,
            "next_interval_days":  next_interval_days,
            "due_at":              due_at,
            "is_weak":             is_weak,
            "weak_reason":         weak_reason,
            "time_decay_applied":  time_decay_applied,
        }

    # ========== 3) 间隔调度 ==========
    if is_correct:
        new_interval_index = min(
            current_interval_index + 1,
            len(INTERVALS) - 1
        )
    else:
        new_interval_index = max(
            current_interval_index - ROLLBACK_STEPS,
            0
        )
    next_interval_days = INTERVALS[new_interval_index]
    due_at             = today + next_interval_days

    # ========== 4) 薄弱标识判定（方案B：先解除后触发）==========
    trigger_reason = None
    release_reason = None

    # 4a. 当前薄弱 → 先检查是否可以解除（掌握度优先）
    #     解除时同步重置 error_count，避免解除后立即因错误数≥阈值再次触发
    if current_is_weak and new_mastery >= WEAK_RELEASE_THRESHOLD:
        is_weak         = False
        new_error_count = 0   # 重置累计错误（解除薄弱 = 重新开始计算）
        release_reason  = "掌握度" + str(int(new_mastery)) + ">=" + str(WEAK_RELEASE_THRESHOLD) + "，解除薄弱并重置错误计数"
    else:
        # 4b. 检查触发条件（任一满足 → 标记薄弱）
        if new_error_count >= WEAK_ERROR_THRESHOLD:
            is_weak = True
            trigger_reason = "累计错误" + str(new_error_count) + "次>=" + str(WEAK_ERROR_THRESHOLD)
        elif new_mastery < WEAK_MASTERY_THRESHOLD:
            is_weak = True
            trigger_reason = "掌握度" + str(int(new_mastery)) + "<" + str(WEAK_MASTERY_THRESHOLD)
        else:
            # 4c. 其他情况保持现状
            is_weak = current_is_weak

    # weak_reason 优先取触发原因，其次解除原因，最后空串
    if trigger_reason is not None:
        weak_reason = trigger_reason
    elif release_reason is not None:
        weak_reason = release_reason
    else:
        weak_reason = ""

    return {
        "new_mastery":         new_mastery,
        "new_streak":          new_streak,
        "new_error_count":     new_error_count,
        "new_interval_index":  new_interval_index,
        "next_interval_days":  next_interval_days,
        "due_at":              due_at,
        "is_weak":             is_weak,
        "weak_reason":         weak_reason,
        "time_decay_applied":  time_decay_applied,
    }
```

### 4.2 极端场景验证

下面用伪代码逻辑手动跑 4 个极端场景，验证结果是否符合预期。

#### 场景 A：连续全对（10 次），难度 3

| 第几次 | is_correct | mastery_before | streak | gain | mastery_after | interval_index | 间隔 |
|---|---|---|---|---|---|---|---|
| 0（首次） | — | — | — | — | 20 | 0 | 1天 |
| 1 | ✅ | 20 | 0 | 8×1×1=8 | 28 | 1 | 2天 |
| 2 | ✅ | 28 | 1 | 8×1×2=16 | 44 | 2 | 4天 |
| 3 | ✅ | 44 | 2 | 8×1×2.58=21 | 65 | 3 | 7天 |
| 4 | ✅ | 65 | 3 | 8×1×3=24 | 89 | 4 | 15天 |
| 5 | ✅ | 89 | 4 | 8×1×3.32=27 | 100（clamp） | 5 | 30天 |
| 6–10 | ✅ | 100 | 5→9 | 增益递减但被 clamp | 100 | 5（保持） | 30天 |

**结果符合预期**：mastery 稳步增长到 100 后不再增长；间隔从 1→2→4→7→15→30 天，之后保持 30 天。

#### 场景 B：连续全错（10 次），难度 3

| 第几次 | is_correct | mastery_before | streak | loss | mastery_after | streak_new | error_count | is_weak |
|---|---|---|---|---|---|---|---|---|
| 0（首次） | — | — | — | — | 20 | 0 | 0 | false |
| 1 | ❌ | 20 | 0 | 10×1=10 | 10 | 0 | 1 | false |
| 2 | ❌ | 10 | 0 | 10×1=10 | 0（clamp） | 0 | 2 | false |
| 3 | ❌ | 0 | 0 | 10×1=10 | 0 | 0 | 3 | **true**（错误≥3） |
| 4–10 | ❌ | 0 | 0 | 10×1=10 | 0 | 0 | 4→10 | true |

**结果符合预期**：mastery 跌至 0 后不再下跌；error_count 累积；第 3 次答错后 is_weak=true。

#### 场景 C：长时间未复习（逾期 60 天）+ 答对难度 3

```
初始状态:
  mastery = 70, current_interval_index = 5 (30天),
  days_since_last = 90 (实际 90 天，预期 30 天)

步骤 1: 时间衰减
  overdue_days       = 90 - 30 = 60 天
  time_decay         = 60 × 0.5 = 30 分
  mastery_after_decay = 70 - 30 = 40

步骤 2: 答对难度 3, streak=0
  gain = 8 × (3/3) × (1 + log2(0+1)) = 8 × 1 × 1 = 8
  new_mastery = 40 + 8 = 48

步骤 3: 间隔调度
  答对 → index+1 = min(5+1,5) = 5（保持第 5 档，30 天）
 （若答错则 index = max(5-2,0) = 3，即 7 天）

步骤 4: 薄弱判定
  mastery=48 < 50 → 若之前非薄弱，48≥30 不触发；若之前薄弱，48<50 不解除
```

**结果符合预期**：逾期 60 天先扣 30 分，答对只追回 8 分，体现"忘得多，追回慢"。

#### 场景 D：刚解除薄弱后又连续答错（验证 error_count 重置机制）

```
初始: mastery=55, error_count=0, is_weak=false
      （上一轮刚解除薄弱，error_count 已被重置为 0）
事件: 连续答错 3 次，难度=1

─── 第 1 次答错 ───
步骤 1: 无时间衰减
步骤 2: loss = 10 × ((6-1)/3) ≈ 17
        new_mastery = 55 - 17 = 38
        new_error_count = 0 + 1 = 1
步骤 3: 4a 解除？current_is_weak=false → 不解除
        4b 触发？e'=1<3 且 m'=38≥30 → 不触发
        4c 保持 → is_weak = false

─── 第 2 次答错 ───
步骤 2: new_mastery = 38 - 17 = 21
        new_error_count = 2
步骤 3: 4a 不解除（current_is_weak=false）
        4b 触发？e'=2<3，但 m'=21<30 → 触发！is_weak = true

─── 第 3 次答错 ───
步骤 2: new_mastery = max(0, 21-17) = 4
        new_error_count = 3
步骤 3: 4a 不解除（current_is_weak=true，但 m'=4<50）
        4b 触发？e'=3≥3 → 触发，is_weak = true（继续保持）
```

**结果符合预期**：解除薄弱后 error_count 从 0 重新计数。连续答错导致掌握度跌破 30 时再次触发薄弱，形成"解除 → 重新积累 → 再触发"的合理循环。若未重置 error_count，第 1 次答错时 e' 就会是 5（≥3）立即重新触发，学生毫无喘息空间。

### 4.3 边界用例测试矩阵（供 C 同学写单元测试）

> 每行一个用例，列出输入与期望输出，可直接转为 JUnit 断言。
> 约定：`iv = [1,2,4,7,15,30]`，`M₀=20, G=8, Λ=10, α=0.5`，`is_first_learn=false`（除非另行注明）。
> `m̃` 表示时间衰减后的掌握度，仅供推导参考，不作为断言对象。

#### 4.3.1 掌握度边界（对应 §1.6.10）

| # | 场景 | d | s | Δt | m | i | c | 期望 m' | 期望关系 | 说明 |
|---|---|---|---|---|---|---|---|---|---|---|
| T1 | 已封顶答对 | 3 | 5 | 0 | 100 | 5 | ✅ | 100 | m' = m̃ | 已达上限，保持封顶 |
| T2 | 已触底答错 | 3 | 0 | 0 | 0 | 0 | ❌ | 0 | m' = m̃ | 已达下限，保持触底 |
| T3 | 封顶答错（应下降） | 3 | 5 | 0 | 100 | 5 | ❌ | 90 | m' < m̃ | ℓ=10×1=10，从 100 下滑 |
| T4 | 触底答对（应上升） | 3 | 0 | 0 | 0 | 0 | ✅ | 8 | m' > m̃ | g=8×1×1=8，从 0 回升 |
| T5 | 难度1答对最小增益 | 1 | 0 | 0 | 50 | 2 | ✅ | ≈52.67 | m' > m̃ | g=8×(1/3)×1≈2.67 |
| T6 | 难度5答错最小损失 | 5 | 0 | 0 | 50 | 2 | ❌ | ≈46.67 | m' < m̃ | ℓ=10×(1/3)≈3.33 |

#### 4.3.2 自洽性回归（非边界必升/必降）

| # | d | s | Δt | m | i | c | 期望 | 断言 |
|---|---|---|---|---|---|---|---|---|
| T7 | 1 | 0 | 0 | 50 | 2 | ✅ | m' > 50 | assertTrue(m' > 50) |
| T8 | 5 | 0 | 0 | 50 | 2 | ✅ | m' > 50 | assertTrue(m' > 50) |
| T9 | 1 | 0 | 0 | 50 | 2 | ❌ | m' < 50 | assertTrue(m' < 50) |
| T10 | 5 | 0 | 0 | 50 | 2 | ❌ | m' < 50 | assertTrue(m' < 50) |
| T11 | 3 | 99 | 0 | 1 | 2 | ✅ | m' > 1 | 连对 99 次仍只升不降 |

#### 4.3.3 时间衰减

| # | d | s | Δt | m | i | c | 期望 m' | 说明 |
|---|---|---|---|---|---|---|---|---|
| T12 | 3 | 0 | 0 | 50 | 2 | ✅ | ≈58 | 无衰减，g=8 |
| T13 | 3 | 0 | 4 | 50 | 2 | ✅ | 58 | iv[2]=4，Δt=4 未逾期，无衰减 |
| T14 | 3 | 0 | 14 | 50 | 2 | ✅ | 53 | 逾期10天，δ=5，m̃=45，+8=53 |
| T15 | 3 | 0 | 104 | 50 | 2 | ✅ | 8 | 逾期100天，δ=50，m̃=0，+8=8 |
| T16 | 3 | 0 | 1000 | 50 | 2 | ❌ | 0 | δ=500，m̃=0，ℓ=10，m'=0 |

#### 4.3.4 streak / error_count 同步

| # | 场景 | s | c | 期望 s' | 期望 e' 变化 |
|---|---|---|---|---|---|
| T17 | 答对 streak+1 | 5 | ✅ | 6 | 不变 |
| T18 | 答错 streak>0 减1 | 5 | ❌ | 4 | +1 |
| T19 | 答错 streak=0 保持0 | 0 | ❌ | 0 | +1 |

#### 4.3.5 首次学习

| # | 场景 | is_first_learn | c | 期望 m' | 期望 s' | 期望 e' | 期望 i' |
|---|---|---|---|---|---|---|---|
| T20 | 首次学习（无论对错） | true | ✅ | 20 | 0 | 0 | 0 |
| T21 | 首次学习（答错也置默认） | true | ❌ | 20 | 0 | 0 | 0 |

#### 4.3.6 薄弱标识状态机

| # | 初始 is_weak | 事件后 e' | 事件后 m' | 期望 is_weak' | 期望 e''（解除后） | 触发/解除 |
|---|---|---|---|---|---|---|
| T22 | false | 3 | 60 | true | 3 | 错误数达阈值触发 |
| T23 | false | 2 | 25 | true | 2 | 掌握度<30 触发 |
| T24 | true | 5 | 55 | false | **0（重置）** | 掌握度≥50 解除，重置错误计数 |
| T25 | true | 5 | 45 | true | 5 | 未达解除线，保持薄弱 |
| T26 | false | 0 | 60 | false | 0 | 无触发条件，保持非薄弱 |
| T27 | true | 3 | 55 | false | **0（重置）** | 掌握度≥50 解除，重置错误计数 |

**判定顺序说明（方案B：先解除后触发）**：当前伪代码采用"先解除后触发"顺序（步骤 4a 先判解除，4b 后判触发）。

- **4a 解除**：若当前 `is_weak=true` 且 `m' ≥ 50`，立即解除，**并重置 `error_count = 0`**。重置是为了避免"解除后下次答题又因历史错误数≥3 再次触发"的死循环（因为 `error_count` 平时只增不减）。
- **4b 触发**：若未解除，再检查 `error_count ≥ 3` 或 `m' < 30`，任一满足则标记薄弱。
- **4c 保持**：既未解除也未触发，保持原状态。

**为何要重置 error_count**：`error_count` 是累计值，答对不变、答错 +1，永远不会自动减少。若解除时不重置，则一旦 `error_count` 达 3，薄弱标识会被永久锁定（每次答题 4b 都会再次触发）。重置后，学生需要再答错 3 次才会重新触发薄弱，形成"努力回升 → 解除 → 重新积累 → 可能再触发"的合理循环。

---

## 5. 参数调参建议（附给算法工程师）

| 调参方向 | 操作 | 预期效果 |
|---|---|---|
| 整体掌握度增长太慢 | `base_gain` 从 8 → 10 | 学生更容易看到进步 |
| 整体掌握度下降太快 | `base_loss` 从 10 → 7 | 降低答错惩罚，减少挫败 |
| 连对奖励过于激进 | `gain_streak_weight` 改为 `1 + 0.5×log2(streak+1)` | 连对增益减半 |
| 时间衰减太慢 | `time_decay_per_day` 从 0.5 → 1.0 | 更严的遗忘模拟 |
| 薄弱标识太容易触发 | `weak_error_threshold` 从 3 → 5；或 `weak_mastery_threshold` 从 30 → 20 | 减少薄弱点数量 |

---

**文档结束**
