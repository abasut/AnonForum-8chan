#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"

echo "========================================"
echo "  8chan — анонимный форум"
echo "========================================"
echo

if ! command -v java >/dev/null 2>&1; then
    echo "[Ошибка] Java не найдена. Установи JDK 17+."
    exit 1
fi

if [ ! -f forum-server.jar ]; then
    echo "Сборка проекта..."
    sh build.sh
fi

echo "Запуск сервера на http://localhost:8080"
echo "Для остановки нажми Ctrl+C"
echo
java -jar forum-server.jar "$@"
