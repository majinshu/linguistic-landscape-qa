# Run with UTF-8 so Chinese logs display correctly
$env:JAVA_TOOL_OPTIONS = "-Dfile.encoding=UTF-8"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
if ($Host.UI.RawUI) { try { $Host.UI.RawUI.BufferSize = @{ Width = 120; Height = 3000 } } catch {} }
mvn spring-boot:run @args
