@echo off
chcp 65001 >nul
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac --release 17 -encoding UTF-8 -d out @sources.txt
if errorlevel 1 (
    echo.
    echo Ошибка сборки. Проверь, что установлен JDK 17 или новее.
    pause
    exit /b 1
)
jar --create --file forum-server.jar --main-class Main -C out .
if errorlevel 1 exit /b 1
echo Сборка успешно завершена: forum-server.jar
