@echo off
setlocal

cd /d %~dp0

if not exist .env copy .env.example .env

docker compose up -d --build
docker compose ps

echo.
echo 部署完成:
echo   抽奖页: http://localhost:8080/
echo   后台:   http://localhost:8080/admin.html
