#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
文言斩 数据库初始化脚本
======================
功能：
  1. 创建 MySQL 数据库（如不存在）
  2. 按依赖顺序执行 schema.sql → data.sql → seed_*.sql
  3. 自动重置 AUTO_INCREMENT 起始值

用法：
  python init_db.py                      # 使用默认配置
  python init_db.py --host localhost --port 3306 --user root --password YOUR_PW --db wenyanzhan

依赖：
  pip install PyMySQL

注意：
  执行前请确保 MySQL 8.0+ 已启动，且连接用户有 CREATE/DROP 权限。
"""

import argparse
import os
import sys
import re

try:
    import pymysql
except ImportError:
    print("[ERROR] 缺少 PyMySQL，请执行：pip install PyMySQL")
    sys.exit(1)

# ------------------------------------------------------------
# 默认配置（与 application.yml 保持一致）
# ------------------------------------------------------------
DEFAULT_HOST = "localhost"
DEFAULT_PORT = 3306
DEFAULT_USER = "root"
DEFAULT_PASSWORD = "Yu@20070728007max"
DEFAULT_DB = "wenyanzhan"

# SQL 文件所在目录（相对于本脚本）
BASE_DIR = os.path.dirname(os.path.abspath(__file__))
RESOURCES_DIR = os.path.join(BASE_DIR, "src", "main", "resources")
SQL_SEED_DIR = os.path.join(BASE_DIR, "sql")

# 执行顺序（严格按依赖排列）
SQL_FILES = [
    ("schema.sql",         os.path.join(RESOURCES_DIR, "schema.sql"),   "建表"),
    ("data.sql",           os.path.join(RESOURCES_DIR, "data.sql"),     "初始系统数据（用户/班级/偏好）"),
    ("seed_words.sql",     os.path.join(SQL_SEED_DIR, "seed_words.sql"),  "词汇种子（120 实词 + 义项）"),
    ("seed_handbook.sql",  os.path.join(SQL_SEED_DIR, "seed_handbook.sql"), "手册补充（古今异义/虚词/通假）"),
    ("seed_questions.sql", os.path.join(SQL_SEED_DIR, "seed_questions.sql"), "题库种子（知识点/题库/题目）"),
    ("seed_zhuanti.sql",   os.path.join(SQL_SEED_DIR, "seed_zhuanti.sql"), "专项题库（通假字/古今异义）"),
    ("seed_zhuanti_choice.sql", os.path.join(SQL_SEED_DIR, "seed_zhuanti_choice.sql"), "专项选择题变体"),
]


def execute_sql_file(cursor, filepath, label):
    """读取并执行一个 SQL 文件，按分号拆分逐条执行。"""
    if not os.path.exists(filepath):
        print(f"  [SKIP] {label}: 文件不存在 ({filepath})")
        return 0

    with open(filepath, "r", encoding="utf-8") as f:
        content = f.read()

    # 简单按分号拆分（跳过注释行）
    statements = []
    current = []
    for line in content.splitlines():
        stripped = line.strip()
        # 跳过纯注释行和空行（但不跳过含有 -- 的数据行）
        if stripped.startswith("--") or stripped == "":
            continue
        current.append(line)
        if stripped.endswith(";"):
            statements.append("\n".join(current))
            current = []
    if current:
        statements.append("\n".join(current))

    count = 0
    for stmt in statements:
        stmt = stmt.strip()
        if not stmt or stmt.startswith("--"):
            continue
        try:
            cursor.execute(stmt)
            count += 1
        except pymysql.Error as e:
            # 打印错误但继续执行（部分种子数据可能有重复 INSERT）
            print(f"  [WARN] SQL 执行警告: {e.args[1] if len(e.args) > 1 else e}")
    return count


def main():
    parser = argparse.ArgumentParser(description="文言斩数据库初始化脚本")
    parser.add_argument("--host", default=DEFAULT_HOST, help="MySQL 主机")
    parser.add_argument("--port", type=int, default=DEFAULT_PORT, help="MySQL 端口")
    parser.add_argument("--user", default=DEFAULT_USER, help="MySQL 用户名")
    parser.add_argument("--password", default=DEFAULT_PASSWORD, help="MySQL 密码")
    parser.add_argument("--db", default=DEFAULT_DB, help="数据库名")
    parser.add_argument("--reset", action="store_true", help="删除并重建数据库（危险！）")
    args = parser.parse_args()

    print("=" * 60)
    print("  文言斩 数据库初始化脚本 v1.0")
    print("=" * 60)
    print(f"  主机: {args.host}:{args.port}")
    print(f"  用户: {args.user}")
    print(f"  数据库: {args.db}")
    print(f"  重置: {'是' if args.reset else '否'}")
    print("=" * 60)

    # Step 1: 连接 MySQL 服务器（不指定数据库）
    print("\n[1/3] 连接 MySQL 服务器...")
    try:
        conn = pymysql.connect(
            host=args.host,
            port=args.port,
            user=args.user,
            password=args.password,
            charset="utf8mb4",
            autocommit=True,
        )
        cursor = conn.cursor()
        print("  [OK] 连接成功")
    except pymysql.Error as e:
        print(f"  [FAIL] 连接失败: {e}")
        sys.exit(1)

    # Step 2: 创建/重置数据库
    print(f"\n[2/3] 准备数据库 '{args.db}'...")
    if args.reset:
        cursor.execute(f"DROP DATABASE IF EXISTS `{args.db}`")
        print(f"  [OK] 已删除旧数据库")
    cursor.execute(
        f"CREATE DATABASE IF NOT EXISTS `{args.db}` "
        f"DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
    )
    print(f"  [OK] 数据库已就绪")
    cursor.execute(f"USE `{args.db}`")
    print(f"  [OK] 已切换到数据库")

    # Step 3: 执行 SQL 文件
    print(f"\n[3/3] 执行 SQL 脚本（共 {len(SQL_FILES)} 个文件）...")
    total_statements = 0
    for i, (filename, filepath, label) in enumerate(SQL_FILES, 1):
        print(f"\n  [{i}/{len(SQL_FILES)}] {filename} — {label}")
        count = execute_sql_file(cursor, filepath, label)
        total_statements += count
        print(f"    执行 {count} 条语句")

    # 完成
    cursor.close()
    conn.close()
    print("\n" + "=" * 60)
    print(f"  数据库初始化完成！共执行 {total_statements} 条 SQL 语句")
    print("=" * 60)
    print("\n测试账号：")
    print("  管理员  admin    / admin123")
    print("  教师    teacher  / teacher123")
    print("  学生    student  / student123")
    print()


if __name__ == "__main__":
    main()
