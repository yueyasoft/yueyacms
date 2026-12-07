@echo off
chcp 65001 >nul
cd /d "%~dp0"
call "%~dp0mvnw.cmd" clean package -DskipTests
if errorlevel 1 goto fail
echo.
echo 编译成功：target\cms.jar
goto end
:fail
echo.
echo 编译失败，请看上面的报错信息
:end
pause
