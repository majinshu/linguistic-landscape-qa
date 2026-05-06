# Linguistic Landscape QA System

语言景观问答系统 - 基于 Spring Boot 的检索工具

## 功能特性

- 支持多种查询方式检索语言景观数据
- 支持 Excel 文件导入
- 集成 LLM 进行智能问答
- 提供 RESTful API 接口

## 技术栈

- Java 17
- Spring Boot 3.2.x
- MySQL 8.0+
- MyBatis
- Maven

## 快速开始

### 环境要求

- JDK 17+
- Maven 3.8+
- MySQL 8.0+

### 本地开发

1. 克隆仓库
```bash
git clone https://github.com/majinshu/linguistic-landscape-qa.git
cd linguistic-landscape-qa
```

2. 创建数据库
```sql
CREATE DATABASE linguistic_landscape CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'll_user'@'localhost' IDENTIFIED BY 'your_password';
GRANT ALL PRIVILEGES ON linguistic_landscape.* TO 'll_user'@'localhost';
FLUSH PRIVILEGES;
```

3. 配置数据库连接
修改 `src/main/resources/application.yml` 中的数据库配置

4. 运行项目
```bash
mvn spring-boot:run
```

5. 访问应用
```
http://localhost:8082
```

## API 接口

### 问答接口

**POST** `/api/qa/search`

请求体：
```json
{
  "question": "你的查询问题",
  "conditions": {
    "content": "内容关键词",
    "font": "字体类型",
    "language": "语言类型",
    "location": "位置信息"
  }
}
```

响应：
```json
{
  "success": true,
  "message": "查询成功",
  "data": [...]
}
```

### 文件上传

**POST** `/api/admin/upload`

支持上传 Excel (.xlsx, .xls) 和 CSV 文件

## Render 部署

1. 访问 [Render](https://render.com/)
2. 登录后点击 "New" -> "Web Service"
3. 选择 "Build and deploy from a Git repository"
4. 输入仓库地址：`https://github.com/majinshu/linguistic-landscape-qa`
5. 配置环境变量：
   - `SPRING_DATASOURCE_URL` - 数据库连接URL
   - `SPRING_DATASOURCE_USERNAME` - 数据库用户名
   - `SPRING_DATASOURCE_PASSWORD` - 数据库密码
   - `LINGVIS_LLM_API_KEY` - LLM API Key
6. 点击 "Create Web Service"

## 环境变量

| 变量名 | 描述 | 必填 |
|--------|------|------|
| SPRING_DATASOURCE_URL | 数据库连接URL | 是 |
| SPRING_DATASOURCE_USERNAME | 数据库用户名 | 是 |
| SPRING_DATASOURCE_PASSWORD | 数据库密码 | 是 |
| LINGVIS_LLM_API_KEY | LLM API密钥 | 是 |
| SPRING_PROFILES_ACTIVE | 运行环境 | 否（默认空） |

## 项目结构

```
src/
├── main/
│   ├── java/com/llqa/
│   │   ├── controller/     # REST API 控制器
│   │   ├── service/        # 业务逻辑层
│   │   ├── mapper/         # MyBatis 映射器
│   │   ├── model/          # 数据模型
│   │   ├── dto/            # 数据传输对象
│   │   ├── config/         # 配置类
│   │   └── LinguisticLandscapeQaApplication.java
│   └── resources/
│       ├── mapper/         # MyBatis XML 配置
│       ├── static/         # 静态资源
│       └── application.yml # 应用配置
└── test/                   # 测试代码
```

## 许可证

MIT License