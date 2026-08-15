# 文言斩

高中文言文学习平台 —— 涵盖词汇精讲、篇章背诵、专项训练、错题复习与学习报告。

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.3.4 · MyBatis-Plus 3.5.9 · Spring Security Crypto (BCrypt) · JWT |
| 前端 | Vue 3.5 · Vite 8 · TypeScript · Element Plus · Pinia · Vue Router |
| 数据库 | MySQL 8.0+ (InnoDB / utf8mb4) |
| 数据库初始化 | SQL 脚本 + Python (`init_db.py`) |

## 目录结构

```
文言斩APP/
├── backend/                     # 后端 Spring Boot 项目
│   ├── src/main/java/com/wenyan/wenyanzhan/
│   │   ├── controller/          # 控制器
│   │   ├── service/             # 业务逻辑
│   │   ├── mapper/              # MyBatis-Plus Mapper
│   │   ├── entity/              # 实体类（31 个表）
│   │   ├── config/              # 配置类（CORS / 全局异常 / MyBatis-Plus）
│   │   ├── interceptor/         # 认证拦截器
│   │   ├── dto/                 # 请求/响应 DTO
│   │   ├── common/              # 通用响应封装
│   │   └── utils/               # 工具类（JWT / 密码加密）
│   ├── src/main/resources/
│   │   ├── application.yml      # Spring Boot 配置
│   │   ├── schema.sql           # 建表脚本（27 张表）
│   │   └── data.sql             # 初始系统数据（用户/班级/偏好）
│   ├── sql/                     # 种子数据 SQL
│   │   ├── seed_words.sql          # 120 实词 + 义项
│   │   ├── seed_handbook.sql       # 古今异义/虚词/通假补充
│   │   ├── seed_questions.sql      # 知识点/题库/题目
│   │   ├── seed_zhuanti.sql        # 通假字/古今异义专项
│   │   └── seed_zhuanti_choice.sql # 专项选择题变体
│   ├── init_db.py               # 数据库初始化脚本（Python）
│   └── pom.xml
├── front/                       # 前端 Vue 3 项目
│   ├── src/
│   │   ├── api/                 # 接口封装
│   │   ├── views/               # 页面组件
│   │   ├── components/          # 公共组件
│   │   ├── router/              # 路由配置
│   │   ├── stores/              # Pinia 状态管理
│   │   ├── types/               # TypeScript 类型定义
│   │   └── styles/              # 全局样式
│   └── package.json
├── .gitignore
└── README.md
```

## 环境要求

- **JDK 17** (推荐 Eclipse Temurin / Microsoft Build of OpenJDK)
- **Node.js 18+** (推荐 20 LTS)
- **MySQL 8.0+** (字符集 utf8mb4)
- **Python 3.8+** (用于数据库初始化，需安装 PyMySQL)
- **Maven 3.9+** (或使用项目自带 Maven Wrapper)

## 快速启动

### 第一步：初始化数据库

```bash
# 1. 安装 Python 依赖
pip install PyMySQL

# 2. 进入后端目录
cd backend

# 3. 执行初始化脚本（使用默认配置，请先修改 init_db.py 中的密码）
python init_db.py

# 如需自定义连接参数：
python init_db.py --host localhost --port 3306 --user root --password YOUR_PASSWORD --db wenyanzhan

# 如需完全重建数据库（会删除所有数据）：
python init_db.py --reset
```

脚本会按以下顺序自动执行：
1. `schema.sql` — 创建 27 张表
2. `data.sql` — 插入初始用户、班级、界面偏好
3. `seed_words.sql` — 120 个实词及义项
4. `seed_handbook.sql` — 古今异义/虚词/通假补充
5. `seed_questions.sql` — 知识点、题库、题目
6. `seed_zhuanti.sql` — 通假字/古今异义专项题
7. `seed_zhuanti_choice.sql` — 专项选择题变体

### 第二步：启动后端

```bash
cd backend

# 方式一：Maven 启动
mvn spring-boot:run

# 方式二：Maven Wrapper 启动
./mvnw spring-boot:run        # Linux/Mac
mvnw.cmd spring-boot:run      # Windows

# 方式三：IDE 启动
# 直接运行 WenYanZhanApplication.java 主类
```

后端启动后监听 `http://localhost:8080`。

### 第三步：启动前端

```bash
cd front

# 安装依赖
npm install

# 开发模式启动
npm run dev

# 生产构建
npm run build
```

前端开发服务器默认监听 `http://localhost:5173`。

## 测试账号

初始化后可直接使用以下账号登录：

| 角色 | 学号/账号 | 密码 |
|------|-----------|------|
| 管理员 | admin001 | admin123 |
| 教师 | teacher001 | teacher123 |
| 学生 | S2026001 | student123 |

> 密码使用 BCrypt (cost=10) 加密存储，与后端 `PasswordUtils.java` 保持一致。

## 数据库说明

### 构建方式

数据库采用 **SQL 脚本 + Python** 的构建方式：

- **SQL 脚本**：`schema.sql` 定义表结构，`data.sql` 和 `seed_*.sql` 提供初始数据
- **Python 脚本** (`init_db.py`)：编排执行顺序、创建数据库、处理错误恢复

### 配置修改

数据库连接信息在两处保持一致：

1. `backend/src/main/resources/application.yml` — Spring Boot 数据源配置
2. `backend/init_db.py` 顶部 `DEFAULT_*` 常量 — Python 初始化脚本配置

修改密码后请同步更新两处。

## API 概览

| 模块 | 路径前缀 | 说明 |
|------|----------|------|
| 认证 | `/api/auth` | 登录、注册、刷新令牌 |
| 用户 | `/api/users` | 用户信息管理 |
| 词汇 | `/api/words` | 文言词条查询 |
| 题库 | `/api/questions` | 题目查询与练习 |
| 练习 | `/api/practice` | 练习会话与作答 |
| 复习 | `/api/review` | 复习任务调度 |
| 班级 | `/api/classes` | 班级管理 |
| 偏好 | `/api/preferences` | 界面偏好设置 |
