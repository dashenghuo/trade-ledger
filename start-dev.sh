#!/usr/bin/env bash
# 用法：./start-dev.sh [mysql|local|excel]，默认 mysql
PROFILE="${1:-mysql}"
ROOT="$(cd "$(dirname "$0")" && pwd)"

echo "启动后端（profile=$PROFILE）..."
(cd "$ROOT/backend" && mvn spring-boot:run -Dspring-boot.run.profiles="$PROFILE") &
BACK_PID=$!

echo "等待后端端口 8080..."
for i in $(seq 1 40); do
  if curl -sf http://localhost:8080/api/health >/dev/null; then break; fi
  sleep 1
done

echo "启动前端..."
(cd "$ROOT/frontend" && npm install && npm run dev) &
FRONT_PID=$!

echo "前端: http://localhost:5173"
echo "后端: http://localhost:8080/api/health"
echo "按 Ctrl+C 停止"
wait "$BACK_PID" "$FRONT_PID"
