@echo off
echo Компиляция Java файлов...
javac FileExplorer.java
if %errorlevel% neq 0 (
    echo Ошибка компиляции!
    pause
    exit /b 1
)

echo Запуск File Explorer...
java FileExplorer
pause
