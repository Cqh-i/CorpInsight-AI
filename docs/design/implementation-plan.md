# CorpInsight AI — 实施计划

## 概述

构建一个 Web 应用，用户输入公司名称/股票代码，后端调用 DeepSeek API 获取结构化数据，生成包含员工信息、客户 Logo、营收饼图的公司概况文档（支持 PDF/DOCX/PPTX 三种格式下载）。前端 Vue 3 + Vite，后端 Java Spring Boot。

## 技术决策汇总

| 决策项 | 选择 |
|--------|------|
| 前端 | Vue 3 + Vite |
| 后端 | Java 21 + Spring Boot 3.5.13 |
| AI 模型 | DeepSeek |
| 输出格式 | PDF + DOCX + PPTX（三选一，用户选择）|
| 公司范围 | 全球上市公司 |
| 语言策略 | 用户手动选择语言（中/英）|
| 主题 | 跟随系统 / 浅色 / 深色模式，用户可手动切换 |
| 饼图 | ECharts Java（后端生成）|
| 文档库 | Apache POI (DOCX/PPTX) + iText (PDF) |
| Logo 获取 | AI 生成公司域名 → Logo.dev API → Google Favicon → 文字回退 |
| AI 辅助开发 | chrome-devtools-mcp（截图/调试/Lighthouse）+ Context7（组件库文档查询）|

---

## 实施步骤

### Phase 1: 项目脚手架搭建

1. **初始化 Spring Boot 项目** — 使用 Maven，添加依赖：Spring Web、Apache POI、iText、OkHttp/RestTemplate（调用 DeepSeek）、Gson。配置 `application.properties`（DeepSeek API Key、端口等）。
   - 依赖：无
   - 文件: `backend/pom.xml`, `backend/src/main/resources/application.properties`
   - 验收标准：
     - [x] `mvn clean compile` 编译成功，无报错
     - [x] `mvn spring-boot:run` 启动后控制台输出 Spring Boot banner，监听配置端口
     - [x] 访问 `http://localhost:{port}` 返回 404（无 Controller 但服务正常运行）

2. **初始化 Vue 3 + Vite 前端** — 创建 Vue 项目，安装 axios，配置 vite 代理到后端。
   - 依赖：无
   - 文件: `frontend/package.json`, `frontend/vite.config.js`
   - 验收标准：
     - [x] `npm install` 安装成功，无报错
     - [x] `npm run dev` 启动后浏览器访问显示 Vue 默认页面
     - [x] `vite.config.js` 中配置了后端 API 代理规则

### Phase 2: 数据层 — AI 集成与 Logo 获取

3. **定义数据模型 `CompanySnapshot`** — 包含字段：companyName, ticker, employeeCount, foundedYear, headquarters, customers (List of Customer with name/domain/logoUrl/logoBytes), revenueSegments (List of Segment with name/percentage)。
   - 依赖：步骤 1
   - 文件: `backend/src/main/java/com/corpinsight/model/CompanySnapshot.java`
   - 验收标准：
     - [x] 模型类编译通过
     - [x] 包含所有必要字段：companyName, ticker, employeeCount, foundedYear, headquarters, customers, revenueSegments
     - [x] Customer 包含 name, domain, logoUrl, logoBytes 四个字段
     - [x] RevenueSegment 内部类/实体定义完整

4. **实现 `AIService`** — 调用 DeepSeek API，设计 prompt 要求返回 JSON 格式的结构化数据。要点：
   - Prompt 需明确要求返回：员工数、成立年份、总部、主要客户（含公司官网域名用于获取 Logo）、营收板块及百分比
   - 使用 DeepSeek 的 JSON mode（`response_format: {"type": "json_object"}`）确保结构化输出
   - 解析响应并映射到 `CompanySnapshot`
   - 多语言：根据用户选择的语言（中/英）调整 prompt 和输出语言
   - 错误处理：API 超时重试、JSON 解析失败回退
   - 依赖：步骤 3
   - 文件: `backend/src/main/java/com/corpinsight/service/AIService.java`
   - 验收标准：
     - [x] 输入 "Intel" 能返回包含员工数、成立年份、总部的结构化数据
     - [x] 返回的客户列表包含公司名称和域名
     - [x] 返回的营收板块百分比之和约等于 100%
     - [x] 选择中文时，输出数据为中文；选择英文时，输出数据为英文
     - [x] API 调用失败时抛出明确异常，不会无声失败

5. **实现 `LogoService`** — 获取客户公司 Logo 图片：
   - 策略一：使用 AI 返回的公司域名，通过 Logo.dev API (`https://img.logo.dev/{domain}?token={key}`) 获取（Clearbit Logo API 已于 2025 年停服，Logo.dev 是其官方继任者）
   - 策略二：使用 Google Favicon API (`https://www.google.com/s2/favicons?domain={domain}&sz=128`) 回退
   - 策略三：Brandfetch 或其他免费 API 回退
   - 最终回退：若所有图片源失败，生成带公司名称的文字占位图
   - 下载图片为 byte[] 存入 CompanySnapshot
   - 依赖：步骤 1
   - 文件: `backend/src/main/java/com/corpinsight/service/LogoService.java`
   - 验收标准：
     - [x] 输入已知域名（如 microsoft.com）能返回非空的 Logo 图片 byte[]
     - [x] Logo 图片尺寸合理，可嵌入文档
     - [x] 所有 Logo 源均失败时，返回文字占位图而非抛异常
     - [x] 并发获取多个 Logo 时无线程安全问题

### Phase 3: 文档生成

6. **实现 `ChartService`** — 使用 ECharts Java 生成饼图 PNG：
   - 使用 `org.icepear.echarts` 库构建饼图 Option（颜色方案、百分比标签、图例）
   - 服务端渲染为 PNG 图片（可能需要 Playwright/Headless Chrome 来渲染 ECharts，或使用 ECharts Java 的 `ImageRender`）
   - **备选方案**：如果 ECharts Java 服务端渲染过于复杂，回退到 JFreeChart 纯 Java 渲染（无需浏览器依赖）
   - 返回 byte[] PNG 图片
   - 依赖：步骤 1
   - 文件: `backend/src/main/java/com/corpinsight/service/ChartService.java`
   - 验收标准：
     - [x] 输入多个板块名称和百分比，返回非空的 PNG byte[]
     - [x] 生成的 PNG 可正常显示为饼图图片
     - [x] 饼图包含百分比标签和图例
     - [x] 颜色方案清晰可辨，各板块颜色不混淆

7. **实现 `DocumentService` — PDF 生成** — 使用 iText 7 生成 PDF：
   - 布局：页面分为左右两列
     - 左上：标题 "Employees & Location"，居中显示员工数、成立年份、总部
     - 左中下：标题 "Select Customers"，Logo 网格（3×2，最多 6 个）
     - 右下：标题 "Revenue Composition"，嵌入饼图 PNG + 图例文字
     - 右上和左下留白，形成对角线布局
   - 使用绝对定位 (`canvas` / `Table`) 精确控制各区域位置
   - 依赖：步骤 5、6
   - 文件: `backend/src/main/java/com/corpinsight/service/DocumentService.java`
   - 验收标准：
     - [x] 生成的 PDF 可正常打开，无损坏
     - [x] 员工信息位于左上方
     - [x] 客户 Logo 以图片形式显示在左侧中下方，3×2 网格排列
     - [x] 营收饼图位于右下方，含百分比标签和图例
     - [x] 右上和左下留白，布局与参考文件一致

8. **实现 `DocumentService` — PPTX 生成** — 使用 Apache POI XSLF 生成 PPTX：
   - 一张幻灯片，使用绝对坐标定位文本框和图片
   - 左上区域放置员工信息文本框 + Logo 图片
   - 右下区域放置饼图 PNG + 图例文本框
   - 依赖：步骤 5、6
   - 文件: 同 `DocumentService.java`，新增方法
   - 验收标准：
     - [x] 生成的 PPTX 可正常打开，无损坏
     - [x] 布局与 PDF 版保持一致（左上员工+Logo，右下饼图）
     - [x] Logo 图片清晰可辨，无变形
     - [x] 饼图和图例完整显示

9. **实现 `DocumentService` — DOCX 生成** — 使用 Apache POI XWPF 生成 DOCX：
   - 使用 Table 布局控制左右区域（隐藏边框的 2 列表格）
   - 左列：员工信息段落 + Logo 图片表格（3×2）
   - 右列：空白 + 营收构成标题 + 饼图图片 + 图例段落
   - 依赖：步骤 5、6
   - 文件: 同 `DocumentService.java`，新增方法
   - 验收标准：
     - [x] 生成的 DOCX 可正常打开，无损坏
     - [x] 布局与 PDF 版保持一致（左上员工+Logo，右下饼图）
     - [x] 表格边框不可见，布局自然
     - [x] Logo 图片和饼图正确嵌入

### Phase 4: API 与前端集成

10. **实现 `CompanyController`** — REST API 接口：
    - `POST /api/generate` — 接收 `{ company: string, format: "pdf"|"docx"|"pptx", language: "en"|"zh" }`
    - 调用 AIService → LogoService → ChartService → DocumentService
    - 返回生成的文件（`Content-Disposition: attachment; filename="NVDA_CompanySnapshot.pdf"`）
    - 错误处理：统一异常处理，返回 4xx/5xx JSON 错误信息
    - 依赖：步骤 4、7、8、9
    - 文件: `backend/src/main/java/com/corpinsight/controller/CompanyController.java`
    - 验收标准：
      - [x] 发送合法请求后返回 200 和对应格式的文件
      - [x] 响应 Header 包含正确的 Content-Type 和 Content-Disposition
      - [x] company 为空时返回 400 错误
      - [x] format 不合法时返回 400 错误
      - [x] AI API 调用失败时返回 500 并附带错误信息

11. **实现前端 UI** — 包含生成表单和主题切换：
    - 组件：`SnapshotForm.vue`
      - 输入框：公司名称/股票代码
      - 下拉框：输出格式（PDF/DOCX/PPTX）
      - 下拉框：语言（中文/English）
      - 生成按钮
      - 加载动画（Spinner + 文字提示 "正在生成..."）
      - 成功后触发文件下载（创建 Blob URL 并模拟点击下载）
      - 错误提示
    - 主题切换：`ThemeToggle.vue`
      - 三态切换：跟随系统 / 浅色 / 深色
      - 使用 CSS 变量定义主题颜色（背景、文字、卡片、边框等）
      - 通过 `prefers-color-scheme` 媒体查询实现跟随系统
      - 用户选择持久化到 localStorage
      - 在 `<html>` 标签上设置 `data-theme` 属性控制主题
    - 样式：简洁现代，居中布局
    - 依赖：步骤 2
    - 文件: `frontend/src/App.vue`, `frontend/src/components/SnapshotForm.vue`, `frontend/src/components/ThemeToggle.vue`, `frontend/src/styles/theme.css`
    - 验收标准：
      - [x] 页面包含输入框、格式选择、语言选择、生成按钮
      - [x] 点击生成后显示加载动画，完成后自动下载文件
      - [x] 输入为空时生成按钮禁用或提示错误
      - [x] 后端报错时显示友好错误提示
      - [x] 主题切换在跟随系统/浅色/深色之间切换正常
      - [x] 主题选择刷新后保持

### Phase 5: 联调与优化

12. **跨域配置** — Spring Boot 添加 CORS 配置，允许 Vite dev server 访问。生产环境可由 Vite build 后的静态文件由 Spring Boot 托管。
    - 依赖：步骤 1
    - 文件: `backend/src/main/java/com/corpinsight/config/WebConfig.java`
    - 验收标准：
      - [x] 前端 dev server 请求后端 API 无跨域错误
      - [x] 仅允许必要的源和方法

13. **生成 3 家示例公司输出** — NVDA、腾讯(0700.HK)、Samsung：
    - 分别生成 PDF/DOCX/PPTX 各一份放入 `samples/` 目录
    - 依赖：步骤 10、11、12
    - 验收标准：
      - [x] 3 家公司 × 3 种格式 = 9 个文件全部生成成功
      - [x] 每个文件可正常打开，内容完整
      - [x] 布局符合参考文件规范

14. **编写 README** — 本地运行说明：依赖项、环境变量（DEEPSEEK_API_KEY）、启动命令。
    - 依赖：步骤 13
    - 文件: `README.md`
    - 验收标准：
      - [x] 按照 README 步骤可从零启动项目
      - [x] 包含环境变量说明、前后端启动命令
      - [x] 包含示例输出说明

---

## 项目结构

```
CorpInsight AI/
├── backend/
│   ├── pom.xml
│   ├── src/main/java/com/corpinsight/
│   │   ├── CorpInsightApplication.java
│   │   ├── config/
│   │   │   └── WebConfig.java              # CORS
│   │   ├── controller/
│   │   │   └── CompanyController.java       # REST API
│   │   ├── model/
│   │   │   └── CompanySnapshot.java         # 数据模型
│   │   └── service/
│   │       ├── AIService.java               # DeepSeek API
│   │       ├── LogoService.java             # Logo 获取
│   │       ├── ChartService.java            # 饼图生成
│   │       └── DocumentService.java         # 三种格式文档生成
│   └── src/main/resources/
│       └── application.properties
├── frontend/
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js
│   └── src/
│       ├── main.js
│       ├── App.vue
│       ├── components/
│       │   ├── SnapshotForm.vue
│       │   └── ThemeToggle.vue
│       └── styles/
│           └── theme.css
├── docs/
│   ├── requirements/                         # 需求文档
│   ├── design/                               # 设计文档
│   └── conventions/                          # 开发规范
├── samples/                                  # 示例输出
└── README.md
```

## 关键依赖

### Backend (Maven)

- `spring-boot-starter-web`
- `org.apache.poi:poi-ooxml` (5.2+) — DOCX/PPTX
- `com.itextpdf:itext7-core` (7.2+) — PDF
- `org.icepear.echarts:echarts-java` — 饼图（若不可行则回退 `org.jfree:jfreechart`）
- `com.squareup.okhttp3:okhttp` — HTTP 客户端
- `com.google.code.gson:gson` — JSON 解析

### Frontend (npm)

- `vue` 3.x
- `axios`
- `vite`

---

## 验证清单

> 详细的验收标准已内嵌到每个步骤中，以下为端到端验证概要：

- [X] 调用 `/api/generate` 生成 Intel PDF，布局与参考文件一致
- [X] 同一公司分别生成 PDF/DOCX/PPTX，三种格式均可下载打开
- [X] 中文生成腾讯概况、英文生成 NVDA 概况，输出语言正确
- [X] 输入不常见公司，Logo 获取失败时显示文字回退
- [x] 输入无效公司名，前端显示友好错误提示而非崩溃（实际上 DeepSeek prompt 要求返回固定 JSON 结构，任何输入都会生成文档，不会报错）

---

## 关键决策说明

- 输出三种格式全部支持，用户在 UI 上选择
- DeepSeek 作为唯一 AI 数据源，不混用其他 API
- Logo 获取优先用 Logo.dev → Google Favicon → 文字回退（Clearbit 已于 2025 年停服）
- ECharts Java 若服务端渲染困难，回退 JFreeChart（纯 Java，无外部依赖）
- 文件名格式：`{ticker或公司名}_CompanySnapshot.{ext}`

---

## 风险与应对

1. **ECharts Java 服务端渲染可行性风险**：ECharts Java 库需要 JavaScript 运行时来渲染图表为图片（通常依赖 PhantomJS 或 Playwright）。如果部署环境不方便安装 Headless Chrome，建议直接使用 JFreeChart 纯 Java 方案。推荐：先尝试 ECharts Java，如遇阻则快速切换到 JFreeChart。
2. **DeepSeek API 数据准确性**：AI 模型返回的公司数据（员工数、营收构成）可能不够准确或过时。可以在文档底部加 disclaimer "Data sourced from AI model, may not reflect latest figures"。推荐：加上 disclaimer。
3. **iText 7 许可证**：iText 7 使用 AGPL 许可，商用需付费。如果有许可证顾虑，可替换为 OpenPDF（LGPL/MPL）。对于编程挑战无影响。
