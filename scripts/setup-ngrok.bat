@echo off
chcp 65001 >nul
setlocal
set "NGROK_DIR=%~dp0ngrok"
set "NGROK_EXE=%NGROK_DIR%\ngrok.exe"
set "NGROK_ZIP=%NGROK_DIR%\ngrok.zip"
set "DOWNLOAD_URL=https://bin.equinox.io/c/bNyj1mQVY4c/ngrok-v3-stable-windows-amd64.zip"

echo ========================================
echo   武当山检索平台 - ngrok 一键安装
echo ========================================
echo.

if exist "%NGROK_EXE%" (
    echo ngrok 已存在: %NGROK_EXE%
    echo 跳过下载。
    goto :config
)

echo 正在下载 ngrok...
if not exist "%NGROK_DIR%" mkdir "%NGROK_DIR%"

powershell -NoProfile -Command ^
    "try { Invoke-WebRequest -Uri '%DOWNLOAD_URL%' -OutFile '%NGROK_ZIP%' -UseBasicParsing } catch { Write-Host '下载失败: ' $_.Exception.Message; exit 1 }"

if not exist "%NGROK_ZIP%" (
    echo 下载失败，请手动访问 https://ngrok.com/download 下载
    pause
    exit /b 1
)

echo 正在解压...
powershell -NoProfile -Command "Expand-Archive -Path '%NGROK_ZIP%' -DestinationPath '%NGROK_DIR%' -Force"
del "%NGROK_ZIP%" 2>nul

:: 若解压到子目录，把 ngrok.exe 移到根目录
if not exist "%NGROK_EXE%" (
    for /r "%NGROK_DIR%" %%f in (ngrok.exe) do (
        move "%%f" "%NGROK_EXE%" >nul 2>&1
        goto :done
    )
)
:done
if not exist "%NGROK_EXE%" (
    echo 解压后未找到 ngrok.exe，请检查 %NGROK_DIR%
    pause
    exit /b 1
)
echo 安装完成: %NGROK_EXE%
echo.

:config
echo ----------------------------------------
echo 【必须】配置 authtoken（免费注册）:
echo   1. 打开 https://dashboard.ngrok.com/signup 注册
echo   2. 登录后访问 https://dashboard.ngrok.com/get-started/your-authtoken
echo   3. 复制 authtoken，在下方输入
echo.
set /p AUTHTOKEN="请粘贴 authtoken（直接回车跳过）: "

if not "%AUTHTOKEN%"=="" (
    "%NGROK_EXE%" config add-authtoken %AUTHTOKEN%
    if errorlevel 1 (
        echo 配置失败，请手动运行: ngrok config add-authtoken 你的token
    ) else (
        echo 配置成功！
    )
) else (
    echo 已跳过。请稍后手动执行:
    echo   scripts\ngrok\ngrok.exe config add-authtoken 你的token
)

echo.
echo 安装完成！运行 scripts\start-tunnel.bat 即可启动隧道。
pause
