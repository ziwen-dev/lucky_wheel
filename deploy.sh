#!/bin/sh
set -eu

cd "$(dirname "$0")"

if [ ! -f .env ]; then
  cp .env.example .env
  echo "已生成 .env，可按需修改数据库密码和端口"
fi

docker compose up -d --build
docker compose ps

echo ""
echo "部署完成："
echo "  抽奖页: http://服务器IP:${APP_PORT:-8080}/"
echo "  后台:   http://服务器IP:${APP_PORT:-8080}/admin.html"
