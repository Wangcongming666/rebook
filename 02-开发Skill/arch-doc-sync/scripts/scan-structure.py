#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
红书社区（RedNote）源码结构扫描脚本（供 arch-doc-sync 反向同步架构文档使用）
输出：
  1. 四层 + common 各层 Java 文件统计
  2. Controller REST API 端点清单
  3. Flyway SQL CREATE TABLE 数据表清单
"""
import os
import re
import sys

BACKEND_ROOT = sys.argv[1] if len(sys.argv) > 1 else "03-源码/backend"
JAVA_ROOT = os.path.join(BACKEND_ROOT, "src/main/java/com/rednote")
SQL_ROOT = os.path.join(BACKEND_ROOT, "src/main/resources/db/migration")

MAPPING_RE = re.compile(
    r'@(Get|Post|Put|Delete|Patch)Mapping(?:\s*\(\s*(?:value\s*=\s*|path\s*=\s*)?"([^"]*)"\s*\)|\s*\(\s*\)|(?![\w(]))'
)
TABLE_RE = re.compile(r"CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?`?(\w+)`?", re.I)


def main():
    print("# RedNote 源码架构事实扫描报告\n")

    # 1. 四层文件统计
    print("## 1. 四层目录文件统计（对照开发视图 V2）")
    layers = ["controller", "application", "domain", "infrastructure", "common"]
    total_files = 0
    for layer in layers:
        ldir = os.path.join(JAVA_ROOT, layer)
        count = 0
        if os.path.isdir(ldir):
            for _, _, files in os.walk(ldir):
                count += sum(1 for f in files if f.endswith(".java"))
        total_files += count
        print(f"- `{layer}/`: {count} 个 Java 文件")
    print(f"- **合计**: {total_files} 个主代码 Java 文件\n")

    # 2. REST 接口提取
    print("## 2. REST API 端点清单（对照 OpenAPI 与逻辑视图 L6）")
    ctrl_dir = os.path.join(JAVA_ROOT, "controller")
    endpoint_count = 0
    if os.path.isdir(ctrl_dir):
        for fname in sorted(os.listdir(ctrl_dir)):
            if not fname.endswith(".java"):
                continue
            src = open(os.path.join(ctrl_dir, fname), encoding="utf-8").read()
            base_match = re.search(r'@RequestMapping\("([^"]*)"\)', src)
            prefix = base_match.group(1) if base_match else ""
            for method, path in MAPPING_RE.findall(src):
                if method == "Request":
                    continue
                endpoint_count += 1
                print(f"- `{method.upper():6s} {prefix}{path}` ({fname})")
    print(f"- **接口总数**: {endpoint_count}\n")

    # 3. Flyway 表清单
    print("## 3. Flyway 数据表清单（对照数据视图 D1/D2）")
    tables = []
    if os.path.isdir(SQL_ROOT):
        for fname in sorted(os.listdir(SQL_ROOT)):
            if not fname.endswith(".sql"):
                continue
            sql = open(os.path.join(SQL_ROOT, fname), encoding="utf-8").read()
            for t in TABLE_RE.findall(sql):
                tables.append((t, fname))
    for t, fname in tables:
        print(f"- `{t}` ({fname})")
    print(f"- **数据表总数**: {len(tables)}")


if __name__ == "__main__":
    main()
