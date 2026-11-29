#!/usr/bin/env bash
# ============================================================
# 餐易订生产构建：前端构建 -> 替换后端 static -> Maven 打包
# 解决 R2：后端 resources/static 内嵌的是上游旧版前端，
# 直接打 jar 会部署出旧界面。本脚本保证 jar 内的前端与当前源码一致。
# 用法：在仓库根目录执行  bash deploy/build-prod.sh
# 产物：food/target/food-*.jar（可执行 jar）
# ============================================================
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT="$(pwd)"

echo "==> [1/4] 构建前端（FoodWeb）"
cd "$ROOT/FoodWeb"
npm install --no-audit --no-fund
npm run build

echo "==> [2/4] 用新构建替换后端 static（先清空旧 assets，避免多版本残留）"
STATIC_DIR="$ROOT/food/src/main/resources/static"
rm -rf "$STATIC_DIR/assets"
mkdir -p "$STATIC_DIR"
cp -r dist/* "$STATIC_DIR/"
echo "    static 已更新：$(grep -o 'assets/index-[^\"]*\.js' "$STATIC_DIR/index.html" | head -1)"

echo "==> [3/4] Maven 打包后端 jar（增量打包，不依赖 clean 插件）"
cd "$ROOT/food"
./mvnw -q package -DskipTests -o 2>/dev/null || ./mvnw -q package -DskipTests
JAR="$(ls -t target/food-*.jar | head -1)"
echo "    产物：$JAR"

echo "==> [4/4] 校验 jar 内前端是否为最新构建"
# 双重校验：① jar 内 index.html 引用的入口文件与刚构建的 dist 一致；
#          ② D-03 的上下架提示文案只存在于新前端，旧前端没有。
DIST_INDEX="$(grep -o 'assets/index-[^"]*\.js' "$ROOT/FoodWeb/dist/index.html" | head -1)"
JAR_INDEX="$(unzip -p "$JAR" BOOT-INF/classes/static/index.html | grep -o 'assets/index-[^"]*\.js' | head -1)"
if [ "$DIST_INDEX" != "$JAR_INDEX" ]; then
  echo "    警告：jar 内前端入口（$JAR_INDEX）与本次构建（$DIST_INDEX）不一致" >&2
  exit 1
fi
if unzip -p "$JAR" 'BOOT-INF/classes/static/assets/*.js' 2>/dev/null | grep -q '菜品已下架'; then
  echo "    OK：jar 内含最新前端（入口 $JAR_INDEX，检测到 D-03 文案）"
else
  echo "    警告：jar 内未检测到最新前端标记，请检查 static 替换是否生效" >&2
  exit 1
fi
echo "构建完成：$ROOT/food/$JAR"
