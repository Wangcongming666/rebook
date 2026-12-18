#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
红书社区（RedNote）代码质量与安全规范扫描脚本（供 test-and-quality Skill 使用）
检查项：
  1. 禁止 System.out.println / System.err.println
  2. 禁止裸 e.printStackTrace()
  3. 禁止 MyBatis ${} 拼接（防 SQL 注入）
  4. 统计后端有效代码行数（不含空行和纯注释）
"""
import os
import re
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "03-源码/backend/src/main/java/com/rednote"

FORBIDDEN_PATTERNS = [
    (re.compile(r"System\.(out|err)\.print"), "禁止使用 System.out/err，请改用 @Slf4j"),
    (re.compile(r"\.printStackTrace\s*\("), "禁止裸 printStackTrace()，请使用 log.error"),
    (re.compile(r"\$\{\w+\}"), "禁止在 SQL/注解中拼接 ${}，请使用 #{} 预编译参数"),
]


def count_effective_lines(src: str) -> int:
    cnt = 0
    in_block = False
    for raw in src.splitlines():
        line = raw.strip()
        if not line:
            continue
        if in_block:
            if "*/" in line:
                in_block = False
            continue
        if line.startswith("/*"):
            if "*/" not in line:
                in_block = True
            continue
        if line.startswith("//") or line.startswith("*"):
            continue
        cnt += 1
    return cnt


def main():
    if not os.path.isdir(ROOT):
        print(f"[ERROR] 目录不存在: {ROOT}")
        sys.exit(2)

    violations = []
    effective_lines = 0
    file_count = 0

    for base, _, files in os.walk(ROOT):
        for fname in sorted(files):
            if not fname.endswith(".java"):
                continue
            file_count += 1
            fpath = os.path.join(base, fname)
            rel = os.path.relpath(fpath, ROOT)
            src = open(fpath, encoding="utf-8").read()
            effective_lines += count_effective_lines(src)
            for idx, line in enumerate(src.splitlines(), 1):
                if line.strip().startswith("//") or line.strip().startswith("*"):
                    continue
                for pat, msg in FORBIDDEN_PATTERNS:
                    if pat.search(line):
                        violations.append(f"{rel}:{idx} - {msg}")

    print(f"[check-quality] 扫描 {file_count} 个 Java 文件，有效代码行数: {effective_lines}")
    if violations:
        print(f"❌ 发现 {len(violations)} 处规范违规：")
        for v in violations:
            print("  -", v)
        sys.exit(1)
    print("✅ 代码质量与安全规范扫描通过（0 违规）！")


if __name__ == "__main__":
    main()
