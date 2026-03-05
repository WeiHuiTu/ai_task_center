#!/bin/bash

# TaskCenter Docker 管理脚本
# 使用方法: ./docker-commands.sh [命令]

set -e

# 颜色定义
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 打印带颜色的消息
print_info() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

print_warn() {
    echo -e "${YELLOW}[WARN]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# 显示帮助信息
show_help() {
    cat << EOF
TaskCenter Docker 管理脚本

使用方法:
    ./docker-commands.sh [命令]

可用命令:
    up           - 启动所有服务（生产模式）
    dev          - 启动开发环境（仅 MongoDB）
    down         - 停止所有服务
    restart      - 重启所有服务
    logs         - 查看所有服务日志
    logs-backend - 查看后端日志
    logs-frontend- 查看前端日志
    logs-mongo   - 查看 MongoDB 日志
    build        - 重新构建并启动服务
    clean        - 停止并删除所有容器、网络和卷
    ps           - 查看服务状态
    shell-backend- 进入后端容器 Shell
    shell-frontend- 进入前端容器 Shell
    shell-mongo  - 进入 MongoDB Shell
    backup-mongo - 备份 MongoDB 数据
    restore-mongo- 恢复 MongoDB 数据

示例:
    ./docker-commands.sh up          # 启动完整环境
    ./docker-commands.sh dev         # 启动开发环境
    ./docker-commands.sh logs        # 查看日志
    ./docker-commands.sh clean       # 清理所有资源

EOF
}

# 启动所有服务
cmd_up() {
    print_info "启动所有服务（生产模式）..."
    docker-compose up -d
    print_info "服务启动完成！"
    print_info "前端访问地址: http://localhost:8181"
    print_info "后端 API 地址: http://localhost:8180"
    print_info "查看日志: ./docker-commands.sh logs"
}

# 启动开发环境
cmd_dev() {
    print_info "启动开发环境（仅 MongoDB）..."
    docker-compose -f docker-compose.dev.yml up -d
    print_info "MongoDB 启动完成！"
    print_info "连接字符串: mongodb://admin:admin123@localhost:27017/taskcenter?authSource=admin"
    print_warn "请手动启动后端和前端服务"
}

# 停止所有服务
cmd_down() {
    print_info "停止所有服务..."
    docker-compose down
    print_info "服务已停止"
}

# 重启所有服务
cmd_restart() {
    print_info "重启所有服务..."
    docker-compose restart
    print_info "服务已重启"
}

# 查看所有日志
cmd_logs() {
    docker-compose logs -f
}

# 查看后端日志
cmd_logs_backend() {
    docker-compose logs -f backend
}

# 查看前端日志
cmd_logs_frontend() {
    docker-compose logs -f frontend
}

# 查看 MongoDB 日志
cmd_logs_mongo() {
    docker-compose logs -f mongodb
}

# 重新构建
cmd_build() {
    print_info "重新构建并启动服务..."
    docker-compose up -d --build
    print_info "服务构建完成！"
}

# 清理所有资源
cmd_clean() {
    print_warn "这将删除所有容器、网络和卷！"
    read -p "确定要继续吗? (y/N) " -n 1 -r
    echo
    if [[ $REPLY =~ ^[Yy]$ ]]; then
        print_info "停止并删除所有资源..."
        docker-compose down -v
        print_info "清理完成"
    else
        print_info "操作已取消"
    fi
}

# 查看服务状态
cmd_ps() {
    docker-compose ps
}

# 进入后端容器
cmd_shell_backend() {
    print_info "进入后端容器..."
    docker exec -it taskcenter-backend sh
}

# 进入前端容器
cmd_shell_frontend() {
    print_info "进入前端容器..."
    docker exec -it taskcenter-frontend sh
}

# 进入 MongoDB Shell
cmd_shell_mongo() {
    print_info "进入 MongoDB Shell..."
    docker exec -it taskcenter-mongodb mongosh -u admin -p admin123
}

# 备份 MongoDB
cmd_backup_mongo() {
    BACKUP_DIR="./mongodb-backup-$(date +%Y%m%d_%H%M%S)"
    print_info "备份 MongoDB 数据到 $BACKUP_DIR ..."

    docker exec taskcenter-mongodb mongodump \
        -u admin \
        -p admin123 \
        --out /tmp/backup

    docker cp taskcenter-mongodb:/tmp/backup "$BACKUP_DIR"

    print_info "备份完成: $BACKUP_DIR"
}

# 恢复 MongoDB
cmd_restore_mongo() {
    if [ -z "$1" ]; then
        print_error "请指定备份目录"
        echo "使用方法: ./docker-commands.sh restore-mongo <备份目录>"
        exit 1
    fi

    print_info "从 $1 恢复 MongoDB 数据..."

    docker cp "$1" taskcenter-mongodb:/tmp/restore

    docker exec taskcenter-mongodb mongorestore \
        -u admin \
        -p admin123 \
        /tmp/restore

    print_info "恢复完成"
}

# 主逻辑
case "${1:-}" in
    up)
        cmd_up
        ;;
    dev)
        cmd_dev
        ;;
    down)
        cmd_down
        ;;
    restart)
        cmd_restart
        ;;
    logs)
        cmd_logs
        ;;
    logs-backend)
        cmd_logs_backend
        ;;
    logs-frontend)
        cmd_logs_frontend
        ;;
    logs-mongo)
        cmd_logs_mongo
        ;;
    build)
        cmd_build
        ;;
    clean)
        cmd_clean
        ;;
    ps)
        cmd_ps
        ;;
    shell-backend)
        cmd_shell_backend
        ;;
    shell-frontend)
        cmd_shell_frontend
        ;;
    shell-mongo)
        cmd_shell_mongo
        ;;
    backup-mongo)
        cmd_backup_mongo
        ;;
    restore-mongo)
        cmd_restore_mongo "$2"
        ;;
    help|--help|-h)
        show_help
        ;;
    *)
        print_error "未知命令: ${1:-}"
        echo ""
        show_help
        exit 1
        ;;
esac
