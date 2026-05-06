# 检查数据库中是否有包含"印刷体"的记录

$connectionString = "jdbc:mysql://localhost:3306/linguistic_landscape?useSSL=false&serverTimezone=UTC"
$username = "root"
$password = "123"

# 检查数据库连接和数据
Write-Host "检查数据库中是否有包含'印刷体'的记录..." -ForegroundColor Green

try {
    # 加载MySQL驱动
    [System.Reflection.Assembly]::LoadWithPartialName("MySql.Data") | Out-Null
    
    # 创建连接
    $connection = New-Object MySql.Data.MySqlClient.MySqlConnection
    $connection.ConnectionString = $connectionString
    $connection.UserID = $username
    $connection.Password = $password
    
    # 打开连接
    $connection.Open()
    
    # 执行查询
    $query = "SELECT id, font FROM linguistic_landscape WHERE font LIKE '%印刷体%'"
    $command = New-Object MySql.Data.MySqlClient.MySqlCommand($query, $connection)
    $reader = $command.ExecuteReader()
    
    # 读取结果
    $count = 0
    while ($reader.Read()) {
        $id = $reader["id"]
        $font = $reader["font"]
        Write-Host "ID: $id, Font: $font" -ForegroundColor Cyan
        $count++
    }
    
    $reader.Close()
    
    # 检查总记录数
    $countQuery = "SELECT COUNT(*) FROM linguistic_landscape"
    $countCommand = New-Object MySql.Data.MySqlClient.MySqlCommand($countQuery, $connection)
    $totalCount = $countCommand.ExecuteScalar()
    
    # 检查font字段不为空的记录数
    $fontCountQuery = "SELECT COUNT(*) FROM linguistic_landscape WHERE font IS NOT NULL AND font != ''"
    $fontCountCommand = New-Object MySql.Data.MySqlClient.MySqlCommand($fontCountQuery, $connection)
    $fontCount = $fontCountCommand.ExecuteScalar()
    
    # 关闭连接
    $connection.Close()
    
    Write-Host "`n查询结果:"
    Write-Host "包含'印刷体'的记录数: $count" -ForegroundColor Green
    Write-Host "总记录数: $totalCount" -ForegroundColor Green
    Write-Host "font字段不为空的记录数: $fontCount" -ForegroundColor Green
    
} catch {
    Write-Host "数据库操作失败: $($_.Exception.Message)" -ForegroundColor Red
}