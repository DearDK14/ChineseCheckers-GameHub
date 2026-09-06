@echo off
cd /d %~dp0
if not exist dist\gamehub-server.jar (
    call build.bat
)
java -jar dist\gamehub-server.jar
