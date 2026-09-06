@echo off
cd /d %~dp0
if not exist out mkdir out
(
  for /r server %%f in (*.java) do @echo %%f
  for /r network %%f in (*.java) do @echo %%f
  for /r model %%f in (*.java) do @echo %%f
  for /r client %%f in (*.java) do @echo %%f
  for /r tests %%f in (*.java) do @echo %%f
) > out\sources.txt
javac -d out @out\sources.txt
if errorlevel 1 exit /b 1
java -cp out tests.AllTests
