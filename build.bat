@echo off
REM Builds the mod and copies the finished jar to .\dist\ (the file players drop in their mods folder).
REM Needs Java 25 and Gradle 9.4+ on your PATH.
call gradle build || exit /b 1
if not exist dist mkdir dist
copy /Y build\libs\bestiary-advisor-*.jar dist\ >nul
del /Q dist\*-sources.jar 2>nul
echo Done. Mod jar:
dir /b dist
