# 公网访问（方案二：localtunnel）

网站未上线前，用 localtunnel 让外网的人访问本地网站。**无需注册，无需下载**，有 Node.js 即可。

## 一、启动隧道

1. **先启动网站**（项目根目录）：
   ```bash
   mvn spring-boot:run
   ```

2. **再启动隧道**：
   ```
   双击 scripts\start-tunnel.bat
   ```

3. 终端会显示公网地址，如：`https://xxx.loca.lt`

4. **隧道密码 = 你的公网 IP**。浏览器打开 https://loca.lt/mytunnelpassword 获取

5. 把「地址」和「密码(IP)」都发给对方。对方在密码框输入 IP，点「点击提交」即可访问

## 二、注意事项

- 同一 IP 在 7 天内只需输入一次密码
- 若出现 "connection refused" 多为防火墙/网络限制，可改用 ngrok
- 每次重启隧道，地址会变，需重新发给对方

---

## 备选：ngrok

若希望对方不用输密码（点「Visit Site」即可），可改用 ngrok：运行 `scripts\setup-ngrok.bat` 安装，再运行 `scripts\start-ngrok.bat`（或先改 start-tunnel.bat 为调用 ngrok）。
