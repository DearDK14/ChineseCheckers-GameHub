@echo off
setlocal enabledelayedexpansion

echo =========================================
echo Building GameHub - Chinese Checkers
echo =========================================

cd /d "%~dp0"

if not exist out mkdir out
if not exist dist mkdir dist

echo Compiling Java sources...
javac -d out server\*.java server\authentication\*.java server\lobby\*.java server\rooms\*.java server\games\*.java server\games\chinesecheckers\*.java server\stats\*.java server\web\*.java network\*.java model\*.java client\*.java tests\*.java
if errorlevel 1 (
    echo Compilation failed!
    exit /b 1
)

echo Running tests...
java -cp out tests.AllTests
if errorlevel 1 (
    echo Tests failed!
    exit /b 1
)

REM --- Package JARs using a staging copy to avoid VS Code file locks ---
if exist out\staging rmdir /s /q out\staging
mkdir out\staging

echo Packaging server.jar...
xcopy /s /e /q /y out\server out\staging\server\ >nul 2>&1
xcopy /s /e /q /y out\network out\staging\network\ >nul 2>&1
xcopy /s /e /q /y out\model out\staging\model\ >nul 2>&1
xcopy /s /e /q /y web out\staging\web\ >nul 2>&1
echo Main-Class: server.GameServer> out\staging\server-manifest.txt
jar cfm dist\gamehub-server.jar out\staging\server-manifest.txt -C out\staging server -C out\staging network -C out\staging model -C out\staging web

echo Packaging client.jar...
xcopy /s /e /q /y out\client out\staging\client\ >nul 2>&1
echo Main-Class: client.ChineseCheckersClient> out\staging\client-manifest.txt
jar cfm dist\gamehub-client.jar out\staging\client-manifest.txt -C out\staging client -C out\staging network -C out\staging model

rmdir /s /q out\staging

echo.
echo Build complete:
echo   dist\gamehub-server.jar  (run: java -jar dist\gamehub-server.jar)
echo   dist\gamehub-client.jar  (run: java -jar dist\gamehub-client.jar)
echo =========================================
