@echo off
REM TaskCenter Docker 管理脚本 (Windows)
REM 使用方法: docker-commands.bat [命令]

setlocal enabledelayedexpansion

if "%1"=="" goto help
if "%1"=="help" goto help
if "%1"=="--help" goto help
if "%1"=="-h" goto help

if "%1"=="up" goto up
if "%1"=="dev" goto dev
if "%1"=="down" goto down
if "%1"=="restart" goto restart
if "%1"=="logs" goto logs
if "%1"=="logs-backend" goto logs_backend
if "%1"=="logs-frontend" goto logs_frontend
if "%1"=="logs-mongo" goto logs_mongo
if "%1"=="build" goto build
if "%1"=="clean" goto clean
if "%1"=="ps" goto ps
if "%1"=="shell-backend" goto shell_backend
if "%1"=="shell-frontend" goto shell_frontend
if "%1"=="shell-mongo" goto shell_mongo

echo [ERROR] 未知命令: %1
echo.
goto help

:up
echo [INFO] 启动所有服务（生产模式）...
docker-compose up -d
echo [INFO] 服务启动完成！
echo [INFO] 前端访问地址: http://localhost:8181
echo [INFO] 后端 API 地址: http://localhost:8180
echo [INFO] 查看日志: docker-commands.bat logs
goto end

:dev
echo [INFO] 启动开发环境（仅 MongoDB）...
docker-compose -f docker-compose.dev.yml up -d
echo [INFO] MongoDB 启动完成！
echo [INFO] 连接字符串: mongodb://admin:admin123@localhost:27017/taskcenter?authSource=admin
echo [WARN] 请手动启动后端和前端服务
goto end

:down
echo [INFO] 停止所有服务...
docker-compose down
echo [INFO] 服务已停止
goto end

:restart
echo [INFO] 重启所有服务...
docker-compose restart
echo [INFO] 服务已重启
goto end

:logs
docker-compose logs -f
goto end

:logs_backend
docker-compose logs -f backend
goto end

:logs_frontend
docker-compose logs -f frontend
goto end

:logs_mongo
docker-compose logs -f mongodb
goto end

:build
echo [INFO] 重新构建并启动服务...
docker-compose up -d --build
echo [INFO] 服务构建完成！
goto end

:clean
echo [WARN] 这将删除所有容器、网络和卷！
set /p confirm="确定要继续吗? (y/N): "
if /i not "%confirm%"=="y" (
    echo [INFO] 操作已取消
    goto end
)
echo [INFO] 停止并删除所有资源...
docker-compose down -v
echo [INFO] 清理完成
goto end

:ps
docker-compose ps
goto end

:shell_backend
echo [INFO] 进入后端容器...
docker exec -it taskcenter-backend sh
goto end

:shell_frontend
echo [INFO] 进入前端容器...
docker exec -it taskcenter-frontend sh
goto end

:shell_mongo
echo [INFO] 进入 MongoDB Shell...
docker exec -it taskcenter-mongodb mongosh -u admin -p admin123
goto end

:help
echo TaskCenter Docker 管理脚本 (Windows)
echo.
echo 使用方法:
echo     docker-commands.bat [命令]
echo.
echo 可用命令:
echo     up           - 启动所有服务（生产模式）
echo     dev          - 启动开发环境（仅 MongoDB）
echo     down         - 停止所有服务
echo     restart      - 重启所有服务
echo     logs         - 查看所有服务日志
echo     logs-backend - 查看后端日志
echo     logs-frontend- 查看前端日志
echo     logs-mongo   - 查看 MongoDB 日志
echo     build        - 重新构建并启动服务
echo     clean        - 停止并删除所有容器、网络和卷
echo     ps           - 查看服务状态
echo     shell-backend- 进入后端容器 Shell
echo     shell-frontend- 进入前端容器 Shell
echo     shell-mongo  - 进入 MongoDB Shell
echo.
echo 示例:
echo     docker-commands.bat up          # 启动完整环境
echo     docker-commands.bat dev         # 启动开发环境
echo     docker-commands.bat logs        # 查看日志
echo     docker-commands.bat clean       # 清理所有资源
echo.

:end
endlocal
