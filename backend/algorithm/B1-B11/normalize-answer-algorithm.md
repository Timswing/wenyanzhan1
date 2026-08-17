# 模块三：挖空答案标准化判定算法（B-09 ~ B-11）

> 版本：v1.0
> 日期：2026-08-11
> 对应需求：B-09（标准化流程）、B-10（判定模型）、B-11（异体字规则）

---

## 0. 参数速查表

| 参数 | 默认值 | 类型 | 说明 |
|---|---|---|---|
| `[可配置] trim_whitespace` | true | bool | **去除首尾空白**（仅首尾，不影响中间） |
| `[可配置] preserve_punctuation` | true | bool | **保留标点**（不移除） |
| `[可配置] convert_fan_to_jian` | true | bool | 繁体转简体 |
| `[可配置] convert_jian_to_fan` | false | bool | 简体转繁体（与上项互斥） |
| `[可配置] case_sensitive` | false | bool | 大小写是否敏感 |
| `[可配置] variant_map` | 见附录 | Map<Char,Char> | 异体字映射表（单表统一，不分级） |
| `[可配置] enable_fuzzy_match` | false | bool | 是否启用近似匹配（容错 1 字） |
| `[可配置] fuzzy_tolerance` | 1 | int | 近似匹配容错字数（一期关闭） |

---

## 1. 解决什么问题

文言文填空题中，学生输入与标准答案之间常有无意义差异：
- 全角「１２３」vs 半角「123」
- 多余的**首尾**空格、换行、不可见字符
- 写了异体字（峯 vs 峰、説 vs 说）
- 大小写不一致（英文部分）

如果直接字符串比较，会把"语义正确但格式不同"的答案判错，打击学生。该算法负责把两边标准化到同一规范形式再比较，做到"宽容格式、严格字面"。

标准化结果同时写入 `recitation_attempts` 表，留存原始输入和判定快照。

---

## 2. 输入输出定义（B-10）

### 2.1 输入

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `user_answer` | string | ✅ | 学生输入的原始答案 |
| `standard_answer` | string | ✅ | 标准答案 |
| `variant_map` | Map<Char,Char> | ⭕ | 自定义异体字表（覆盖默认） |
| `options` | NormalizeOptions | ⭕ | 开关选项（见 §0） |

### 2.2 输出

| 输出 | 类型 | 说明 | 对应表字段 |
|---|---|---|---|
| `normalized_user` | string | 标准化后的学生答案 | recitation_attempts.answer（可用于快照） |
| `normalized_standard` | string | 标准化后的标准答案 | 判定快照 |
| `is_correct` | bool | 二者标准化后是否相等 | recitation_attempts.is_correct |
| `attempt_record` | object | 答题记录（含原始输入、提示次数、耗时等） | recitation_attempts 整行 |

---

## 3. 标准化管道（B-09）

### 3.1 管道步骤（顺序敏感，共 7 步）

管道记为 `N(s)`，输入原始字符串，输出标准化字符串。

| 步骤 | 操作 | 函数 | 说明 |
|---|---|---|---|
| 1 | 全角 → 半角 | $F_1(s)$ | 全角数字、字母、ASCII 标点转半角 |
| 2 | 去首尾空白 | $F_2(s)$ | **仅**移除字符串首尾的空白字符（默认开启） |
| 3 | **保留标点** | $F_3(s)$ | 不变（默认不移除标点；若关闭保留则移除） |
| 4 | 繁简转换 | $F_4(s)$ | 默认繁转简（可配置方向或关闭） |
| 5 | 异体字转换 | $F_5(s)$ | 按 variant_map 替换异体字 → 规范字 |
| 6 | 大小写统一 | $F_6(s)$ | 默认不敏感（英文小写，可配置敏感） |
| 7 | 逐字符比较 | $C(u, s)$ | 严格相等 → is_correct=true |

**管道表达式**：

$$
N(s) = F_6(F_5(F_4(F_3(F_2(F_1(s))))))
$$

$$
\text{is\_correct} = C(N(\text{user\_answer}),\; N(\text{standard\_answer}))
$$

> 注意：`user_answer` 和 `standard_answer` 必须走**完全相同的管道**，否则会因标准不一致而误判。

---

### 3.2 各步骤细节

#### 步骤 1：全角 → 半角 $F_1$

**转换规则**：
- 全角数字：`０-９` (U+FF10–U+FF19) → `0-9` (U+0030–U+0039)
- 全角大写字母：`Ａ-Ｚ` (U+FF21–U+FF3A) → `A-Z` (U+0041–U+005A)
- 全角小写字母：`ａ-ｚ` (U+FF41–U+FF5A) → `a-z` (U+0061–U+007A)
- 全角空格：`　` (U+3000) → ` ` (U+0020)
- 全角 ASCII 标点：`！＃％＆（）＊＋，－．／：；＜＝＞？＠［］＾＿｀｛｜｝～` → 对应半角

**公式**：对于全角字符 $c$（码点 0xFF01–0xFF5E），半角码点 = $c$ 的码点 − 0xFEE0。

```
F_1(c) = if c in [0xFF01, 0xFF5E]: code_point(c) - 0xFEE0
         elif c == 0x3000:             0x0020
         else:                          c
```

#### 步骤 2：去首尾空白 $F_2$

**仅移除字符串首尾**的空白字符（中间的空白保留）：

移除的字符集（Unicode 空白类别）：
- 普通空格 ` ` (U+0020)
- Tab `\t` (U+0009)
- 换行 `\n` (U+000A)、回车 `\r` (U+000D)
- 全角空格 `　` (U+3000)
- 零宽字符：`\u200B` `\u200C` `\u200D` `\uFEFF`

$$
F_2(s) = \text{trim}(s, \text{WHITESPACE\_SET})
$$

> 若 `trim_whitespace=false`，则 $F_2(s) = s$（恒等）。

**与 strip 的区别**：`trim` 只移除首尾空白，保留字符串中间的空白。例如：
- `"  abc  "` → `"abc"`（首尾空白被移除）
- `"a  b  c"` → `"a  b  c"`（中间空白保留）
- `"\u200Babc\u200B"` → `"abc"`（首尾零宽字符被移除）

#### 步骤 3：保留/移除标点 $F_3$

- 默认 `preserve_punctuation=true` → $F_3(s) = s$（保留标点，不做改动）
- 若关闭 → $F_3(s)$ = 移除中英文标点

标点移除字符集（关闭时）：
- 中文：`，。、；：？！""''（）【】《》—…`
- 英文：`,.;:?!'"()[]{}<>`

#### 步骤 4：繁简转换 $F_4$

- 默认 `convert_fan_to_jian=true` → 繁转简
- `convert_jian_to_fan=true` → 简转繁（互斥，仅一个为 true）
- 两者都 false → $F_4(s) = s$（不转换）

> 繁简映射表采用 OpenCC 标准词库，可在实现阶段替换。映射是逐字替换。

#### 步骤 5：异体字转换 $F_5$

按 `variant_map` 逐字符替换：

$$
F_5(c) = \text{variant\_map}.\text{getOrDefault}(c, c)
$$

若字符不在映射表中，保持不变。

**默认内置映射表（部分）**：

| 异体字 | 规范字 | 说明 |
|---|---|---|
| 峯 | 峰 | 山峰 |
| 嶽 | 岳 | 山岳 |
| 説 | 说 | 说客 |
| 徧 | 遍 | 普遍 |
| 箇 | 个 | 个人 |
| 叢 | 丛 | 草丛 |
| 壇 | 坛 | 祭坛 |
| 粧 | 妆 | 化妆 |
| 麪 | 面 | 面条 |
| 麤 | 粗 | 粗细 |

> 完整默认表在代码实现中提供，此处仅为示例。单表统一，不按教材分级。

#### 步骤 6：大小写统一 $F_6$

- 默认 `case_sensitive=false` → 英文全部转小写
- 若为 true → $F_6(s) = s$（区分大小写）

$$
F_6(s) = \begin{cases} \text{toLowerCase}(s) & \text{不敏感} \\ s & \text{敏感} \end{cases}
$$

#### 步骤 7：逐字符比较 $C$

$$
C(u, s) = (u == s)
$$

严格相等才返回 `true`。若启用模糊匹配（一期关闭），则用编辑距离：

$$
C'(u, s) = (\text{edit\_distance}(u, s) \leq \text{fuzzy\_tolerance})
$$

---

## 4. 异体字规则（B-11）

### 4.1 判定流程（结合 B-10）

```
输入: raw_user_answer, raw_standard_answer, hint_count, duration

步骤 A: 对学生答案走管道 N
  normalized_user = N(raw_user_answer)

步骤 B: 对标准答案走管道 N（同一管道！）
  normalized_standard = N(raw_standard_answer)

步骤 C: 逐字符严格比较
  is_correct = (normalized_user == normalized_standard)

步骤 D: 写入 recitation_attempts 记录【FR-03】
  attempt = {
    session_id, sentence_id,
    answer: raw_user_answer,          # 保留原始答案
    is_correct,                        # 判定结果
    hint_count,                        # 提示次数
    duration,                          # 耗时（毫秒/秒）
    normalized_snapshot: {              # 快照，便于回溯
      nu: normalized_user,
      ns: normalized_standard,
      variant_map_version: "v1.0",
      options: {...}
    }
  }
  INSERT INTO recitation_attempts (attempt)

返回: { normalized_user, normalized_standard, is_correct, attempt_record }
```

### 4.2 规则要点

1. **同一管道**：学生答案和标准答案必须走完全相同的标准化步骤，否则会误判
2. **保留原始**：`recitation_attempts.answer` 必须存原始输入（非标准化后的），标准化结果仅存快照字段
3. **逐字严格**：一期不启用模糊匹配，避免错判
4. **单表异体字**：不按教材分级，统一用内置表；支持通过 variant_map 参数覆盖

---

## 5. 伪代码

### 5.1 主函数：`evaluate_cloze_answer`

```python
def evaluate_cloze_answer(
    raw_user: str,
    raw_standard: str,
    variant_map: dict = None,   # 覆盖默认异体字表
    options: dict = None,
    session_id: str = None,
    sentence_id: str = None,
    hint_count: int = 0,
    duration: int = 0,
) -> dict:
    """
    挖空答案标准化判定（B-09/B-10/B-11）
    返回: { normalized_user, normalized_standard, is_correct, attempt_record }
    """
    # ========== 可配置参数（可覆盖默认）==========
    OPTS = {
        "trim_whitespace":        True,     # [可配置] 去除首尾空白
        "preserve_punctuation":   True,     # [可配置] 保留标点
        "convert_fan_to_jian":    True,     # [可配置]
        "convert_jian_to_fan":    False,    # [可配置] 与上项互斥
        "case_sensitive":         False,    # [可配置]
        "enable_fuzzy_match":     False,    # [可配置]
        "fuzzy_tolerance":        1,        # [可配置]
    }
    if options:
        OPTS.update(options)

    # ========== 默认异体字表 ==========
    DEFAULT_VARIANT_MAP = {
        "峯": "峰", "嶽": "岳", "説": "说", "徧": "遍",
        "箇": "个", "叢": "丛", "壇": "坛", "粧": "妆",
        "麪": "面", "麤": "粗",
        # ... 完整表在实现中补充
    }
    vm = variant_map if variant_map else DEFAULT_VARIANT_MAP

    # ========== 管道调用 ==========
    normalized_user     = normalize(raw_user, OPTS, vm)
    normalized_standard = normalize(raw_standard, OPTS, vm)

    # ========== 严格比较 ==========
    if OPTS["enable_fuzzy_match"]:
        # 一期关闭，保留接口
        is_correct = (edit_distance(normalized_user, normalized_standard)
                     <= OPTS["fuzzy_tolerance"])
    else:
        is_correct = (normalized_user == normalized_standard)

    # ========== 构造答题记录 ==========
    attempt_record = {
        "session_id":   session_id,
        "sentence_id":  sentence_id,
        "answer":       raw_user,              # 原始输入，不存标准化
        "is_correct":   is_correct,
        "hint_count":   hint_count,
        "duration":     duration,
        "snapshot": {
            "nu":                normalized_user,
            "ns":                normalized_standard,
            "variant_map_ver":   "v1.0",
            "options":           dict(OPTS),   # 选项快照
        },
    }

    # 写入 recitation_attempts 表（如果 session_id 非空）
    if session_id and sentence_id:
        insert("recitation_attempts", attempt_record)

    return {
        "normalized_user":     normalized_user,
        "normalized_standard": normalized_standard,
        "is_correct":          is_correct,
        "attempt_record":      attempt_record,
    }
```

### 5.2 管道子函数：`normalize`

```python
def normalize(s: str, opts: dict, vm: dict) -> str:
    """
    标准化管道 N(s) = F6(F5(F4(F3(F2(F1(s))))))
    纯函数：相同输入永远相同输出，无副作用
    """
    # F1: 全角 → 半角
    s = _fullwidth_to_halfwidth(s)

    # F2: 去首尾空白（仅首尾，保留中间）
    if opts["trim_whitespace"]:
        s = _trim_whitespace(s)

    # F3: 标点处理（默认保留；关闭则移除）
    if not opts["preserve_punctuation"]:
        s = _strip_punctuation(s)

    # F4: 繁简转换（互斥）
    if opts["convert_fan_to_jian"]:
        s = _fan_to_jian(s)
    elif opts["convert_jian_to_fan"]:
        s = _jian_to_fan(s)
    # 两者都 false: 不转换

    # F5: 异体字转换（逐字替换）
    chars = []
    for c in s:
        chars.append(vm.get(c, c))   # 不在表中保持不变
    s = "".join(chars)

    # F6: 大小写统一
    if not opts["case_sensitive"]:
        s = s.lower()

    return s
```

### 5.3 辅助子函数骨架

```python
def _fullwidth_to_halfwidth(s: str) -> str:
    """全角转半角：码点 0xFF01-0xFF5E 减 0xFEE0；U+3000→空格"""
    out = []
    for c in s:
        cp = ord(c)
        if 0xFF01 <= cp <= 0xFF5E:
            out.append(chr(cp - 0xFEE0))
        elif cp == 0x3000:
            out.append(" ")
        else:
            out.append(c)
    return "".join(out)

def _trim_whitespace(s: str) -> str:
    """去除首尾空白（仅首尾，不影响中间）"""
    WS = {" ", "\t", "\n", "\r", "\u3000", "\u200B", "\u200C", "\u200D", "\uFEFF"}
    # 从左侧移除空白
    left = 0
    while left < len(s) and s[left] in WS:
        left += 1
    # 从右侧移除空白
    right = len(s) - 1
    while right >= left and s[right] in WS:
        right -= 1
    return s[left:right + 1]

def _strip_punctuation(s: str) -> str:
    """保留标点关闭时才调用，移除中英文标点"""
    PUNCT = set("，。、；：？！\"''（）【】《》—…,.;:?!'\"()[]{}<>")
    return "".join(c for c in s if c not in PUNCT)

def _fan_to_jian(s: str) -> str:
    """繁转简（实际实现引入 OpenCC 词库）"""
    # 伪代码：return opencc.convert(s, config="t2s.json")
    return s  # 骨架

def _jian_to_fan(s: str) -> str:
    """简转繁"""
    # 伪代码：return opencc.convert(s, config="s2t.json")
    return s  # 骨架

def edit_distance(a: str, b: str) -> int:
    """Levenshtein 编辑距离（一期不用，预留）"""
    # 标准 DP 实现
    return 0
```

---

## 6. 典型管道示例（帮助理解）

| 示例 | 原始输入 | N(s) 结果 | 步骤说明 |
|---|---|---|---|
| A1 全角 | `「學而時習之」` | `"学而时习之"` | F1全角转半 + F4繁转简（标点保留） |
| A2 首尾空格 | `"  學而  "` | `"学而"` | F2去首尾空白 + F4繁转简 |
| A3 中间空格 | `"學  而  時  習之"` | `"學  而  時  習之"` | F2仅去首尾，中间空白保留 |
| A4 异体字 | `"山峯嶽麓"` | `"山峰岳麓"` | F5 峯→峰, 嶽→岳 |
| A5 混合 | `"  子曰：「學而時習之」，不亦說乎？  "` | `"子曰：「学而时习之」，不亦说乎？"` | F2首尾空白 + F1全角 + F4繁转简，标点保留 ✅ |
| A6 英文 | `"  Hello  WORLD  "` | `"hello  world"` | F2首尾空白 + F6 lower（中间空格保留） |
| A7 首尾零宽 | `"\u200B學而\u200B"` | `"学而"` | F2去首尾零宽 + F4繁转简 |

---

## 7. Java 翻译对照（写给 C 同学）

| 伪代码 | Java 等价写法 |
|---|---|
| `s.lower()` | `s.toLowerCase(Locale.ROOT)` |
| `dict.getOrDefault(c, c)` | `variantMap.getOrDefault(c, c)` |
| `ord(c)` / `chr(cp)` | `c.codePointAt(0)` / `new String(Character.toChars(cp))` |
| `char in SET` | `WHITESPACE_SET.contains(c)` |
| `insert(...)` | `recitationAttemptsMapper.insert(attempt)` |
| `_fan_to_jian` | 引入 `com.github.houbb:opencc4j` 库，`ZhConverterUtil.convertToSimple(s)` |
| `_trim_whitespace` | `s.strip()` 或自定义 trim 函数 |

**实体类建议**：

```java
class NormalizeResult {
    String normalizedUser;
    String normalizedStandard;
    Boolean isCorrect;
    RecitationAttempt attemptRecord;
}

class RecitationAttempt {
    String  id;                 // UUID
    String  sessionId;
    String  sentenceId;
    String  answer;             // 原始输入，不存标准化
    Boolean isCorrect;
    Integer hintCount;
    Integer duration;           // 毫秒
    String  snapshotNu;         // 快照：标准化学生答案
    String  snapshotNs;         // 快照：标准化标准答案
    String  snapshotOptions;    // JSON 序列化的 options
}
```

---

## 8. 边界声明

| 场景 | 行为 |
|---|---|
| null / 空字符串输入 | `user_answer=""` 与 `standard_answer=""` 判为相等（都空）；一者空一者非空 → 不相等 |
| 标准答案含异体字 | 走同一管道，两边都转为规范字后比较（不会把标准答案误判） |
| 答案含 emoji / 罕见 Unicode | 不在管道中处理，原样保留；若影响判定需在 variant_map 中补充 |
| variant_map 中出现循环映射（峯→峰→峯） | 只做一轮替换，无循环；按表单向映射 |
| preserve_punctuation=false 且 raw_standard 有标点 | 两边都移除标点后比较，正确 |
| 答案中间有空白字符 | trim 不处理中间空白，保留原样；若标准答案也无此空白则判错 |

---

## 9. 功能验证编号（FR）

| FR 编号 | 验证内容 | 对应章节 |
|---|---|---|
| FR-03 | 答题记录写入 recitation_attempts 表，保留原始输入和提示次数 | §4.1 判定流程、§5.1 主函数 |

---

**文档结束**