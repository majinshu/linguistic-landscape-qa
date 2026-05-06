@echo off
chcp 65001 >nul
set "NGROK_EXE=%~dp0ngrok\ngrok.exe"
echo ========================================
echo   武当山检索平台 - 公网隧道 (ngrok)
echo ========================================
echo.
if exist "%NGROK_EXE%" ("%NGROK_EXE%" http 8082) else (ngrok http 8082)
if errorlevel 1 echo 请先运行 scripts\setup-ngrok.bat 安装 ngrok
pause
