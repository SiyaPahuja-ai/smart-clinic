@echo off
rem Build WITHOUT Maven. Optional jars (flatlaf, sqlite-jdbc, mysql-connector-j) go into lib\
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 --release 17 -d out -cp "lib\*" @sources.txt || exit /b 1
copy src\main\resources\*.sql out\ >nul
del sources.txt
echo Built into out\  -  run with run.bat
