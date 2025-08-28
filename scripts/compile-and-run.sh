#!/bin/bash
echo "Компиляция Java файлов..."
javac FileExplorer.java
if [ $? -ne 0 ]; then
    echo "Ошибка компиляции!"
    exit 1
fi

echo "Запуск File Explorer..."
java FileExplorer
