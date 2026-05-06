@echo off
chcp 65001 >nul
set FILE_PATH=%~1
if "%FILE_PATH%"=="" set FILE_PATH=D:\归档\分析结果.xlsx
echo [本地导入] 使用堆内存 2GB，文件: %FILE_PATH%
mvn -q compile exec:java -Dexec.mainClass="com.llqa.ExcelImportFromFile" -Dexec.args="%FILE_PATH%" -Dexec.jvmArgs="-Xmx2g -Dfile.encoding=UTF-8"
pause
