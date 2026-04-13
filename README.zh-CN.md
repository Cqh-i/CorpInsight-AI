[English](README.md) | 简体中文

# CorpInsight AI

一个使用 AI 生成公司快照文档（PDF / DOCX / PPTX）的 Web 应用。输入公司名称或股票代码，应用会调用 DeepSeek API 获取结构化数据，然后生成一份可下载的单页报告，包含员工信息、客户 Logo 和营收构成饼图。

## 环境要求

- **Java 21**（OpenJDK 或 Oracle JDK）
- **Node.js 18+** 及 npm
- **Maven**（已通过 `mvnw` wrapper 内置）

## 环境变量

| 变量 | 必填 | 说明 |
|---|---|---|
| `DEEPSEEK_API_KEY` | 是 | [DeepSeek 开放平台](https://platform.deepseek.com/) 的 API Key |
| `LOGO_DEV_TOKEN` | 否 | [Logo.dev](https://logo.dev/) 令牌，用于获取高质量 Logo。未设置时回退到 Google Favicon |
| `HTTP_PROXY_HOST` | 否 | 外部 API 调用的代理主机（如 `127.0.0.1`） |
| `HTTP_PROXY_PORT` | 否 | 代理端口（如 `10809`） |

## 快速开始

### 1. 设置环境变量

```bash
# Linux/macOS
export DEEPSEEK_API_KEY=your_api_key_here

# Windows PowerShell
$env:DEEPSEEK_API_KEY = "your_api_key_here"
```

### 2. 启动后端

```bash
cd backend
./mvnw spring-boot:run
```

后端启动在 `http://localhost:8080`。

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端启动在 `http://localhost:5173`，API 请求会代理到后端。

### 4. 生成快照

在浏览器中打开 `http://localhost:5173`，输入公司名称（如 `NVIDIA`、`Apple`、`腾讯`），选择导出格式和语言，然后点击 **Generate Snapshot**。

## 截图展示

### 前端界面

| 浅色模式 | 深色模式 |
|:---:|:---:|
| ![浅色模式](docs/screenshots/Frontend%20UI/light-mode.png) | ![深色模式](docs/screenshots/Frontend%20UI/dark-mode.png) |

### 生成结果

| PDF | DOCX | PPTX |
|:---:|:---:|:---:|
| ![PDF](docs/screenshots/result/pdf.png) | ![DOCX](docs/screenshots/result/docx.png) | ![PPTX](docs/screenshots/result/image.png) |

## 项目结构

```
CorpInsight AI/
├── backend/                  # Java 21 + Spring Boot 3.5
│   ├── pom.xml
│   └── src/main/java/com/corpinsight/
│       ├── adapter/controller/   # REST API（POST /api/generate）
│       ├── common/               # 常量、枚举、AOP 切面、工具类
│       ├── config/               # CORS、Web 配置
│       ├── infra/                # 外部 HTTP 客户端（DeepSeek、Logo）
│       ├── model/                # CompanySnapshot 数据模型
│       └── service/              # AI、Logo、Chart、Document 服务
├── frontend/                 # Vue 3 + Vite + Element Plus
│   └── src/
│       ├── api/                  # Axios API 模块
│       ├── components/           # SnapshotForm、ThemeToggle
│       ├── constants/            # localStorage 常量
│       └── store/                # Vuex 主题状态
├── docs/
│   ├── design/                   # 实现方案
│   ├── requirements/             # 编程挑战题目
│   └── conventions/              # 编码规范
└── samples/                  # 生成的示例输出
```

## 运行测试

### 后端

```bash
cd backend
./mvnw test
```

### 前端

```bash
cd frontend
npm test
```

## 示例输出

启动后端后，生成示例：

```bash
# NVIDIA（英文，PDF）
curl -X POST http://localhost:8080/api/generate \
  -H "Content-Type: application/json" \
  -d '{"company":"NVIDIA","format":"pdf","language":"en"}' \
  --output NVIDIA.pdf

# 腾讯（中文，DOCX）
curl -X POST http://localhost:8080/api/generate \
  -H "Content-Type: application/json" \
  -d '{"company":"0700.HK","format":"docx","language":"zh"}' \
  --output Tencent.docx
```

预生成的示例在 `samples/` 目录下（已 gitignore，不包含在仓库中）。

## 技术栈

| 层级 | 技术 |
|---|---|
| 前端 | Vue 3、Vite、Element Plus、Vuex 4、Axios、SCSS |
| 后端 | Java 21、Spring Boot 3.5、Maven |
| AI | DeepSeek API (deepseek-chat) |
| 文档生成 | iText 7 (PDF)、Apache POI (DOCX/PPTX) |
| 图表 | JFreeChart（服务端饼图渲染） |
| Logo | Logo.dev API，Google Favicon 兜底 |
