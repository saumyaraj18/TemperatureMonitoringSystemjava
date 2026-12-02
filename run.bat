@echo off
REM Windows: double-click ya terminal me "run.bat" likho
if not exist bin mkdir bin
javac -encoding UTF-8 -d bin src\tempmonitor\*.java
if errorlevel 1 (
    echo Compile error! JDK install hai? "javac -version" check karo.
    pause
    exit /b
)
java -cp bin tempmonitor.Main
