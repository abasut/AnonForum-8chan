@echo off
chcp 65001 >nul
title 8chan Server
cd /d "%~dp0"

echo ========================================
echo   8chan — анонимный форум
echo ========================================
echo.

where java >nul 2>&1
if errorlevel 1 (
    echo [Ошибка] Java не найдена. Установи JDK 17+ и добавь в PATH.
    pause
    exit /b 1
)

if not exist forum-server.jar (
    echo Сборка проекта...
    call build.bat
    if errorlevel 1 (
        echo Сборка не удалась.
        pause
        exit /b 1
    )
)

echo Запуск сервера на http://localhost:8080
echo Для остановки нажми Ctrl+C
echo.
java -jar forum-server.jar
echo.
echo Сервер остановлен.
pause
