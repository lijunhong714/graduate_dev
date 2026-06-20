# 🏥 SCH — Smart Community Healthcare（智慧社区医疗系统）

SCH 是一套全栈**社区智慧医疗服务平台**，面向社区医生、居民及系统管理员，提供在线预约挂号、AI 智能分诊、电子健康档案、实时在线问诊、健康宣教、疫情预警与数据可视化等核心功能。

---

## 📋 目录

- [技术栈](#-技术栈)
- [系统角色与功能](#-系统角色与功能)
- [项目结构](#-项目结构)
- [快速开始](#-快速开始)
  - [环境要求](#环境要求)
  - [后端启动](#后端启动)
  - [前端启动](#前端启动)
- [AI 智能分诊](#-ai-智能分诊)
- [核心业务流程](#-核心业务流程)
- [API 文档](#-api-文档)
- [部署](#-部署)

---

## 🛠 技术栈

### 后端

| 技术 | 版本 | 用途 |
|------|------|------|
| Java | 17 | 运行环境 |
| Spring Boot | 2.7.3 | 应用框架 |
| MyBatis-Plus | 3.5.3.1 | ORM / 数据库访问 |
| MySQL | 8.0 | 关系型数据库 |
| Redis | — | 缓存与会话管理 |
| Druid | 1.2.1 | 数据库连接池 |
| JWT (jjwt) | 0.9.1 | 用户认证 |
| Knife4j (Swagger) | 3.0.2 | API 文档 |
| LangChain4j | 0.32.0 | LLM 集成（DeepSeek + Ollama） |
| WebSocket | — | 实时医患聊天 |
| Aliyun OSS | 3.10.2 | 文件/图片上传 |
| Apache POI | 3.16 | Excel 处理 |
| Lombok | 1.18.20 | 代码简化 |

### 前端

| 技术 | 版本 | 用途 |
|------|------|------|
| Vue | 3.5 | UI 框架（Composition API） |
| Vite | 7.3 | 构建工具 |
| TypeScript | 5.9 | 类型安全 |
| Pinia | 3.0 | 状态管理 |
| Vue Router | 4.6 | 前端路由 |
| Element Plus | 2.13 | UI 组件库 |
| Axios | 1.13 | HTTP 客户端 |
| ECharts | 6.0 | 数据可视化图表 |

### AI / LLM

- **LangChain4j** 集成 **DeepSeek API**（`deepseek-chat` 模型）—— 通用 AI 任务
- **Ollama** 部署自定义 `triage-ai` 模型（基于 `deepseek-r1:1.5b` 微调）—— 急诊分诊症状分类

---

## 👥 系统角色与功能

### 🏛 管理员（Admin）

- 账户管理：创建/编辑医生、居民、管理员账户
- 健康宣教：发布健康科普文章
- 疫情预警：发布和管理疫情/疾病爆发告警
- 操作日志：审计系统操作记录
- 系统配置：全局参数配置
- 数据可视化：年龄分布、科室分布、预约趋势等统计图表

### 🩺 医生（Doctor）

- **医生工作台**：每日概览与待处理事项
- **预约管理**：查看患者预约队列，处理挂号
- **患者档案**：查看居民电子健康档案（就诊记录、检查报告、既往病史）
- **在线问诊**：通过 WebSocket 与居民实时文字聊天
- **诊断报告**：撰写出院/诊断报告
- **就诊管理**：记录门诊就诊信息
- **排班管理**：设置个人出诊时间表

### 🏠 居民（Resident）

- **居民首页**：个人仪表盘
- **预约挂号**：选择医生并预约，支持 **AI 智能分诊** 评估紧急程度
- **健康档案**：查看个人就诊记录、诊断报告、检查报告、既往病史
- **在线问诊**：与医生实时聊天咨询
- **健康宣教**：浏览健康科普内容

---

## 📁 项目结构

```
graduate_dev/
├── SCH_backend/                    # Java Spring Boot 后端（Maven 多模块）
│   ├── common/                     # 公共模块：配置、工具类、常量、拦截器、异常处理
│   ├── pojo/                       # 领域模型：Entity、DTO、VO
│   ├── server/                     # 业务逻辑：Controller、Service、Mapper、WebSocket
│   ├── web/                        # 应用入口：Spring Boot 主类、配置文件（yml）
│   ├── triage_model/               # Ollama 分诊模型定义（Modelfile）
│   ├── logs/                       # 日志输出目录
│   ├── Dockerfile                  # Docker 镜像构建
│   └── pom.xml                     # Maven 父 POM
│
├── SCH_frontend/                   # Vue 3 + TypeScript 前端
│   ├── src/
│   │   ├── api/                    # Axios API 服务模块（按业务域划分）
│   │   ├── assets/                 # 静态资源
│   │   ├── components/             # 可复用 Vue SFC 组件
│   │   │   ├── admin/              # 管理员组件
│   │   │   ├── doctor/             # 医生组件
│   │   │   ├── resident/           # 居民组件
│   │   │   ├── consultation/       # 在线问诊聊天面板
│   │   │   └── common/             # 公共组件（如疫情预警横幅）
│   │   ├── router/                 # Vue Router 路由配置与导航守卫
│   │   ├── stores/                 # Pinia 状态管理
│   │   ├── types/                  # TypeScript 类型定义
│   │   ├── utils/                  # 工具模块（WebSocket 客户端等）
│   │   └── views/                  # 页面级视图（Login、Admin/Doctor/Resident Dashboard）
│   ├── public/                     # 公共静态资源
│   ├── vite.config.ts              # Vite 配置（端口3000，API代理到8080）
│   └── package.json
│
└── README.md
```

---

## 🚀 快速开始

### 环境要求

- **JDK 17**+
- **Maven 3.8**+
- **Node.js 18**+
- **MySQL 8.0**
- **Redis**
- **Ollama**（可选，用于 AI 分诊）

### 后端启动

```bash
# 1. 进入后端目录
cd SCH_backend

# 2. 创建数据库并导入数据
# 在 MySQL 中创建数据库 family_doctor，字符集 utf8mb4

# 3. 修改配置文件
# 编辑 web/src/main/resources/application-dev.yml
#   配置 MySQL 连接、Redis 地址、DeepSeek API Key、Ollama 地址等

# 4. 编译并启动（开发环境）
mvn clean install -DskipTests
cd web
mvn spring-boot:run -Dspring-boot.run.profiles=dev

# 服务启动后访问：http://localhost:8080
# API 文档地址：http://localhost:8080/doc.html
```

### 前端启动

```bash
# 1. 进入前端目录
cd SCH_frontend

# 2. 安装依赖
npm install

# 3. 启动开发服务器
npm run dev

# 开发服务器启动后访问：http://localhost:3000
# API 请求自动代理到后端 8080 端口
```

---

## 🤖 AI 智能分诊

系统集成了基于大语言模型的急诊分诊功能：

1. **模型**：使用 Ollama 部署自定义 `triage-ai` 模型（Modelfile 位于 `SCH_backend/triage_model/`）
2. **底座模型**：基于 DeepSeek-R1 1.5B 微调
3. **分级标准**：四色分诊体系

| 等级 | 名称 | 描述 | 建议处置 |
|------|------|------|----------|
| 一级（红色） | 危重 | 生命体征不稳定，需立即抢救 | 立即进入抢救室 |
| 二级（橙色） | 危重 | 有生命危险或严重并发症风险 | 15分钟内处理 |
| 三级（黄色） | 急症 | 存在潜在风险但生命体征稳定 | 30分钟内处理 |
| 四级（绿色） | 非急症 | 慢性病或轻症 | 可择期就诊 |

**备选方案**：当 Ollama 不可用时，系统自动 fallback 到 **DeepSeek API**（通过 LangChain4j 集成）。

---

## 🔄 核心业务流程

### 预约挂号流程

```
居民登录 → 选择科室/医生 → 描述症状 → AI 分诊评估紧急程度
→ 选择时间段 → 提交预约 → 医生端查看预约队列 → 接诊处理
```

### 在线问诊流程

```
居民发起问诊 → 选择在线医生 → WebSocket 建立连接 → 实时文字聊天
→ 医生回复建议 → 结束会话 → 聊天记录保存
```

---

## 📖 API 文档

后端集成了 Knife4j（Swagger 增强），开发环境启动后访问：

```
http://localhost:8080/doc.html
```

所有 API 按 Controller 分组，支持在线调试。主要 API 模块：

- **公共接口**：登录、注册、文件上传、科室查询
- **管理员接口**：账户管理、医生管理、健康宣教、疫情预警、操作日志、系统配置、数据图表
- **医生接口**：预约管理、患者档案、在线问诊、诊断报告、就诊管理、排班管理
- **居民接口**：医生查询、预约挂号、健康档案、在线问诊、健康宣教

---

## 🐳 部署

### 后端 Docker 部署

```bash
cd SCH_backend

# 构建镜像
docker build -t sch-backend .

# 运行容器
docker run -d \
  --name sch-backend \
  -p 8080:8080 \
  -e SPRING_PROFILES_ACTIVE=prod \
  sch-backend
```

### 前端生产构建

```bash
cd SCH_frontend

# 构建生产包
npm run build

# dist/ 目录即为静态文件，部署到 Nginx 等 Web 服务器
```

---

## 📝 License

本项目仅供学习与毕业设计使用。

---

> 🤖 毕业设计项目 —— 智慧社区医疗系统（Smart Community Healthcare）
