@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "%~dp0target\cms.jar" goto nojar
echo 正在导出默认站点 127.0.0.1
java -Dfile.encoding=UTF-8 -jar "%~dp0target\cms.jar" --spring.main.web-application-type=none --cms.export-default-site=default-site
if errorlevel 1 goto fail
echo.
echo 导出好了，在 default-site 文件夹（数据、模板、样式、图片都在里面）
goto end
:nojar
echo 找不到 target\cms.jar
echo 请先运行 编译.bat
goto end
:fail
echo.
echo 导出失败，请看上面的报错
echo 常见原因：数据库没启动
echo 或者没有 127.0.0.1 这个站点
:end
pause
