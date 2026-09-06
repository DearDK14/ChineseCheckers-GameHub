@echo off
cd /d %~dp0
if not exist dist\gamehub-client.jar (
    call build.bat
)
java -jar dist\gamehub-client.jar
