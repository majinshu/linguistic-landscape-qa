# 从 D:\归档\分析结果.xlsx 提取「图片名称」列图片到 uploads/row_1.png, row_2.png ...
# 需要先 mvn compile，然后本脚本用 4GB 堆运行，避免大文件 OOM
$ErrorActionPreference = "Stop"
$proj = "e:\检索工具"
$excel = "D:\归档\分析结果.xlsx"
if ($args.Count -ge 1) { $excel = $args[0] }

Push-Location $proj
try {
    if (-not (Test-Path "target\classes\com\llqa\ExtractExcelImagesToUploads.class")) {
        Write-Host "Compiling..."
        mvn -q compile
    }
    $cp = "target\classes"
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\poi\poi-ooxml\5.2.5\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\poi\poi\5.2.5\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\commons\commons-collections4\4.4\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\commons-codec\commons-codec\1.15\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\commons\commons-math3\3.6.1\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\com\zaxxer\SparseBitSet\1.2\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\logging\log4j\*\*.jar -Recurse -Filter "*.jar" | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\commons-io\commons-io\2.11.0\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\commons\commons-compress\1.21\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\xmlbeans\xmlbeans\5.2.1\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\poi\poi-ooxml-lite\5.2.5\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\commons-logging\commons-logging\1.2\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    Get-ChildItem $env:USERPROFILE\.m2\repository\org\apache\commons\commons-compress\1.21\*.jar | ForEach-Object { $cp += ";" + $_.FullName }
    # Use Maven to get full classpath
    mvn -q dependency:build-classpath -Dmdep.outputFile=target/cp.txt -DincludeScope=compile -DincludeScope=runtime 2>$null
    if (Test-Path target/cp.txt) {
        $cp = "target\classes;" + (Get-Content target/cp.txt -Raw).Trim()
    }
    Write-Host "Extracting images (heap 4GB)..."
    & java -Xmx4g -Dfile.encoding=UTF-8 -cp $cp com.llqa.ExtractExcelImagesToUploads $excel
} finally {
    Pop-Location
}
