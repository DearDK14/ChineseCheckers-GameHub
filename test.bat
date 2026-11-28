@echo off
cd /d "%~dp0"
if not exist out mkdir out
javac -d out server\*.java server\authentication\*.java server\lobby\*.java server\rooms\*.java server\games\*.java server\games\chinesecheckers\*.java network\*.java model\*.java client\*.java tests\*.java
if errorlevel 1 exit /b 1
java -cp out tests.AllTests
