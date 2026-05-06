@echo off
chcp 65001 >nul
echo ========================================
echo   武当山检索平台 - 公网隧道 (localtunnel)
echo ========================================
echo.
echo 需 Node.js。请确保网站已在 localhost:8082 运行
echo.
echo 【隧道密码 = 你的公网 IP】
echo 密码获取: 浏览器打开 https://loca.lt/mytunnelpassword
echo 把「地址」和「密码(IP)」都发给对方！
echo.
echo ----------------------------------------
npx --yes localtunnel --port 8082
pause
