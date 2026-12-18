#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
红书社区（RedNote）四层整洁架构依赖方向守卫脚本
强制规则（与架构文档 L4 / V3 / V7 同步）：
  - R-01: controller 仅允许依赖 application / domain / common（禁止直接依赖 infrastructure）
  - R-02: domain 仅允许依赖 common（禁止引入 Spring / MyBatis / Servlet 等框架包）
  - R-03: infrastructure 仅允许依赖 domain / common（禁止反向依赖 application / controller）
  - application 仅允许依赖 domain / common（禁止直接依赖 controller / infrastructure 实现）
"""
import os
import re
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "03-源码/backend/src/main/java/com/rednote"

ALLOWED_LAYER_DEPS = {
    "controller": {"controller", "application", "domain", "common"},
    "application": {"application", "domain", "common"},
    "domain": {"domain", "common"},
    "infrastructure": {"infrastructure", "domain", "common"},
    "common": {"common"},
}

FORBIDDEN_DOMAIN_PREFIXES = (
    "org.springframework",
    "com.baomidou",
    "jakarta.servlet",
    "javax.servlet",
    "org.apache.ibatis",
    "io.minio",
)

IMPORT_RE = re.compile(r"^\s*import\s+(?:static\s+)?([\w.]+);", re.M)


def detect_layer(rel_path: str):
    parts = rel_path.replace("\\", "/").split("/")
    for p in parts:
        if p in ALLOWED_LAYER_DEPS:
            return p
    return None


def main():
    if not os.path.isdir(ROOT):
        print(f"[ERROR] 目录不存在: {ROOT}")
        sys.exit(2)

    errors = []
    checked = 0

    for base, _, files in os.walk(ROOT):
        for fname in sorted(files):
            if not fname.endswith(".java"):
                continue
            fpath = os.path.join(base, fname)
            rel = os.path.relpath(fpath, ROOT)
            layer = detect_layer(rel)
            if not layer:
                continue
            checked += 1
            src = open(fpath, encoding="utf-8").read()

            for imp in IMPORT_RE.findall(src):
                if imp.startswith("com.rednote."):
                    segs = imp.split(".")
                    if len(segs) >= 3:
                        target_layer = segs[2]
                        if target_layer in ALLOWED_LAYER_DEPS and target_layer not in ALLOWED_LAYER_DEPS[layer]:
                            errors.append(f"[R-01/R-03] {rel}: 层 '{layer}' 禁止依赖 '{target_layer}' ({imp})")
                if layer == "domain":
                    for bad in FORBIDDEN_DOMAIN_PREFIXES:
                        if imp.startswith(bad):
                            errors.append(f"[R-02] {rel}: domain 层禁止引入框架依赖 ({imp})")

    print(f"[check-layering] 已扫描 {checked} 个 Java 源文件（目录: {ROOT}）")
    if errors:
        print(f"❌ 发现 {len(errors)} 处架构分层违规：")
        for err in errors:
            print("  -", err)
        sys.exit(1)
    print("✅ 四层架构依赖方向校验通过（0 违规）！")


if __name__ == "__main__":
    main()
