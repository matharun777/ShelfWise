@echo off
REM Build and run ShelfWise on Windows
REM   run.bat        -> start the app
REM   run.bat test   -> run the tests
if exist out rmdir /s /q out
dir /s /b src\*.java test\*.java > sources.txt
javac -d out @sources.txt
del sources.txt
if errorlevel 1 exit /b 1
if "%1"=="test" (
    java -cp out com.shelfwise.LibraryTest
) else (
    java -cp out com.shelfwise.ui.ConsoleApp
)
