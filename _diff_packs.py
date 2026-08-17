# -*- coding: utf-8 -*-
import os, difflib

PROJ = r"d:\Programming\archaist-android\甲同学\archaist-android(1)"
PACKS = ["词汇学习-一词多义功能源码包", "刷题训练功能源码包"]

# files whose diff we want to inspect (skip README)
WANT = [
 "词/front\\src\\views\\student\\WordsView.vue",
 "词/front\\src\\types\\vocabulary.ts",
 "词/front\\src\\api\\vocabulary.ts",
 "词/front\\src\\api\\request.ts",
 "词/backend\\...\\controller\\UnitsController.java",
 "词/backend\\...\\controller\\WordsController.java",
 "词/backend\\...\\entity\\WordMeanings.java",
 "词/backend\\...\\entity\\Words.java",
 "词/backend\\...\\mapper\\WordMeaningsMapper.java",
 "词/backend\\...\\mapper\\WordsMapper.java",
 "刷/backend\\...\\controller\\PracticeController.java",
 "刷/backend\\...\\controller\\QuestionsController.java",
 "刷/backend\\...\\controller\\WrongQuestionsController.java",
 "刷/backend\\...\\dto\\response\\WrongQuestionVO.java",
 "刷/backend\\...\\entity\\Questions.java",
 "刷/backend\\...\\mapper\\PracticeAttemptsMapper.java",
 "刷/backend\\...\\mapper\\PracticeSessionsMapper.java",
 "刷/backend\\...\\mapper\\QuestionOptionsMapper.java",
 "刷/backend\\...\\mapper\\QuestionsMapper.java",
 "刷/backend\\...\\mapper\\WrongQuestionsMapper.java",
 "刷/front\\src\\types\\practice.ts",
 "刷/front\\src\\types\\wrong.ts",
]

def norm_lines(p):
    with open(p, encoding="utf-8-sig") as fh:
        return [ln.rstrip("\r\n") for ln in fh.read().splitlines()]

for pack in PACKS:
    tag = "词" if pack.startswith("词汇") else "刷"
    base = os.path.join(PROJ, pack)
    stem = "backend/src/main/java/com/wenyan/wenyanzhan"     # for building target path
    for root, dirs, fs in os.walk(base):
        for f in fs:
            if not f.lower().endswith((".java", ".ts", ".vue", ".sql", ".py")):
                continue
            rel = os.path.relpath(os.path.join(root, f), base)
            key = tag + "/" + rel.replace("\\", "\\\\")
            # normal form for matching
            nkey = (tag + "/" + rel).replace("\\", "/")
            nkey_short = nkey.replace("backend/src/main/java/com/wenyan/wenyanzhan/", "backend/.../").replace("backend/src/main/resources/", "backend/resources/")
            src = os.path.join(base, rel)
            tgt = os.path.join(PROJ, rel)
            if not os.path.exists(tgt):
                continue
            a = norm_lines(src); b = norm_lines(tgt)
            if a == b:
                continue
            chg = sum(1 for x in difflib.unified_diff(a, b, lineterm="", n=0)
                      if x.startswith(("+", "-")) and x[1:] != "")
            # only inspect small diffs (<=24 changed lines), skip README
            if chg > 24 or f.endswith(".md"):
                continue
            print("#"*70)
            print("FILE:", nkey_short)
            d = list(difflib.unified_diff(a, b, "src", "proj", lineterm="", n=1))
            for x in d:
                if x.startswith(("+", "-", "@@")) and x[1:] != "":
                    print(x)