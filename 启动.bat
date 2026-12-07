@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "%~dp0target\cms.jar" goto nojar
echo 正在启动 CMS，请不要关闭这个窗口
echo 后台地址：http://localhost/admin （用站点的域名打开，就是那个站点的后台）
echo.
java -Dfile.encoding=UTF-8 -jar "%~dp0target\cms.jar"
if errorlevel 1 goto fail
goto end
:nojar
echo 找不到 target\cms.jar，请先运行 编译.bat
goto end
:fail
echo.
echo 启动失败。常见原因：config\application.yml 里的数据库账号密码不对，MySQL 没有启动，或者 80 端口被别的程序占着
:end
echo.
pause
