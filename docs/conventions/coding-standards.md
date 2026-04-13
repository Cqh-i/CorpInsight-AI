# CorpInsight AI — 编码规范

> 本文件为完整的人类参考文档（中文），AI 使用的精简版见 `.github/` 下的 `copilot-instructions.md`、`java.instructions.md`、`vue.instructions.md`。

---

## 一、通用规范

### 1.1 语言约定

代码注释、日志打印统一使用英文。

### 1.2 先证据后改代码

任何问题修复、性能优化、重构改动，都必须遵循"先证据后改代码"原则：

1. **先建立基线**：改动前收集可量化的证据（日志、指标、测试结果、复现步骤等）。
2. **改动后复测对比**：用相同方法收集改动后的数据，给出 PASS/FAIL + 差异详情。
3. **禁止无证据改动**：没有数据支撑不得进行重构或优化。

### 1.3 修复 Bug 必须补充单元测试

任何明确的 Bug 修复（fix/bugfix）都必须在同一个改动中新增或更新对应的自动化测试（优先单元测试，其次集成测试），并遵循以下强制流程：

- **先补测试再修复**：在改代码前，先新增/补齐一个测试用例用于稳定复现该 Bug（该测试在旧代码上应稳定失败）。
- **再修复代码转绿**：修复根因后，使该测试稳定通过，并完成相关回归测试。
- 若确实无法补充测试，必须明确说明"不确定/无法补充"的具体原因（例如缺乏可测试边界、第三方不可控、环境无法模拟），并给出可落地的替代验证方式与后续补测计划。

### 1.4 根因必须根治（No Workaround）

解决问题时必须优先定位并修复**根本原因**，**严格禁止任何 workaround（临时兜底/绕过/打补丁）**。不允许用前端逻辑、重试、吞错、降级、假成功、隐藏错误等方式来"掩盖"后端/数据/网络/配置/第三方导致的问题。

#### 强制规则

1. **先归因后修改**：先判断根因归属——前端 / 后端 / 网关&网络 / 数据库&缓存 / 配置 / 第三方服务。
2. **根因在哪，就从哪里修**：
   - 根因在后端/数据/网络/配置/第三方：必须输出并落实对应系统的根治改动（接口契约、错误码、超时、幂等、数据一致性、限流、鉴权、缓存策略、网关配置等）。
   - 根因在前端：必须修复前端自身逻辑/状态/并发/渲染/兼容等根因。
3. **禁止补丁化**：不得提出或实现任何"绕过根因"的方案；不得把后端缺陷长期固化为调用方逻辑。
4. **证据驱动**：根因未确认前，不得给可能错误的结论；必须先说明缺哪些证据以及如何采集（服务端日志、链路追踪、接口响应、错误码、抓包、监控指标、复现步骤）。
5. **必须给验收**：根治方案必须包含验收标准、回归测试点、以及可观测指标（日志/监控告警/错误率/延迟）。

---

## 二、后端规范（Java / Spring Boot）

### 2.1 包结构

```
src/main/java/com/corpinsight
├── adapter/                --- 外部流量入口处理包
│   ├── controller/         --- 控制器层，处理 HTTP 请求
│   ├── jobs/               --- 定时任务处理
│   ├── listener/           --- 事件监听处理
│   └── websocket/          --- WebSocket 相关处理
├── common/                 --- 公共模块，存放配置类、工具类等
├── model/                  --- 数据模型 / DTO
├── service/                --- 业务逻辑层，处理核心业务逻辑
└── infra/                  --- 系统流量出口兼底层基础设施
    ├── cache/              --- 缓存（包含 Redis）
    └── dal/                --- 数据库访问层，包含 DAO、Mapper、Repository 等
```

### 2.2 命名规范

| 类别 | 规则 | 示例 |
|------|------|------|
| 类名 | PascalCase，按角色加后缀 | `CompanyController`, `AIService` |
| 方法/变量 | camelCase | `generateSnapshot`, `companyName` |
| 常量 | UPPER_SNAKE_CASE | `MAX_RETRY_COUNT` |
| 包名 | 全小写，无下划线 | `com.corpinsight.service` |
| Controller | `*Controller` 结尾 | `CompanyController` |
| Service | `*Service` 结尾 | `AIService` |
| 领域模型 | 名词，无后缀 | `CompanySnapshot` |
| 请求 DTO | `*Input` 结尾 | `GenerateInput` |
| 响应 DTO | `*Output` 结尾 | `ErrorOutput` |
| 传输 DTO | `*DTO` 结尾 | `CustomerDTO` |
| 异常类 | `*Exception` 结尾 | `AIServiceException` |
| 枚举类 | `*Enum` 结尾 | `ExportFormatEnum` |

### 2.3 API 响应格式

- **文件下载**：成功时返回二进制流，设置 `Content-Type` 和 `Content-Disposition` Header。
- **错误响应**：统一 JSON 格式：
  ```json
  { "code": "100001", "message": "Company name is required" }
  ```
- 业务响应码（`code`）使用 6 位字符串，与 HTTP 状态码解耦：
  - `"000000"` — 业务成功（用于返回 JSON 时，文件流不使用此结构）
  - `"1xxxxx"` — 参数校验 / 客户端错误
  - `"2xxxxx"` — AI 服务相关错误
  - 具体编码在 `common/` 中以常量统一定义，禁止硬编码
- HTTP 状态码保持标准语义：`200` 成功，`400` 客户端错误，`500` 服务端错误。
- 使用 `@RestControllerAdvice` + `@ExceptionHandler` 全局异常处理。

### 2.4 JSON 库

使用 **Gson**（不使用 Jackson）。

### 2.5 配置文件

使用 `application.properties`（不使用 YAML）。

### 2.6 测试规范

- 测试目录 `src/test/java` 镜像 `src/main/java` 的包结构。
- 测试类命名：`{ClassName}Test.java`。
- 使用 JUnit 5 + Mockito。

### 2.7 提交前检查

执行 `mvn test`，测试全部通过后再提交代码。

### 2.8 禁止魔法值

禁止在代码中出现未经定义的魔法字符串（Magic String）和魔法数值（Magic Number）。所有具有业务含义的字面量必须定义为 `static final` 常量或枚举，集中管理、统一引用。

### 2.9 Guard Clause（卫语句）

使用 Guard Clause 减少条件嵌套：先处理异常/边界情况并提前 `return`（或 `throw`），保持主逻辑在方法最外层，禁止不必要的 `if-else` 深层嵌套。

### 2.10 流量入口/出口日志

- 所有流量入口（`adapter/`）和出口（`infra/`）层的方法，由 AOP 切面（`TrafficLoggingAspect`）统一打印日志。
- 切面自动记录：入参（`[IN]`）、出参/返回值摘要（`[OUT]`）、处理耗时（毫秒）。
- 异常时记录 `[ERR]`（异常类名 + 耗时），然后重新抛出。
- 禁止在 `adapter/` 和 `infra/` 层手动添加入口/出口日志——切面已统一处理。
- 允许保留业务语义的日志（如校验后的归一化参数）。

---

## 三、前端规范（Vue 3 / Vite）

### 3.1 代码风格

- 使用**选项式 API (Options API)**，不使用 Composition API / `<script setup>`。
- 组件文件名 **PascalCase**，且必须多词组合（`SnapshotForm.vue`，而非 `Form.vue`）。

### 3.2 UI 组件库

统一使用 **Element Plus**。

### 3.3 状态管理

使用 **Vuex**。

### 3.4 样式规范

- 使用 **SCSS** 编写。
- 颜色必须使用 `var(--ciai-color-*)` 主题变量（由 `src/assets/styles/global.scss` 统一注入），禁止硬编码颜色值（`#rrggbb` / `rgb()` / `rgba()` / `hsl()`）。
- 深色模式适配：依赖 `--ciai-color-*` 在 `.dark` 下自动切换，不要在业务组件里堆 `:root.dark` 覆盖。

### 3.5 目录结构

```
frontend/src/
├── api/                  # API 请求封装（按模块拆分）
├── assets/
│   └── styles/           # 全局样式、主题变量（global.scss）
├── components/           # 公共/可复用组件
├── constants/            # 常量定义（localStorageKeys.js 等）
├── store/                # Vuex store
├── views/                # 页面级组件
├── App.vue
└── main.js
```

### 3.6 localStorage 规范

统一使用 `src/constants/localStorageKeys.js` 中定义的常量作为 key，禁止在代码中硬编码 localStorage key 字符串。

### 3.7 媒体查询约束

当前仅处理 `max-width: 768px`（移动端/窄屏）一档。

### 3.8 测试规范

- 测试框架：**Vitest** + `@vue/test-utils`。
- 测试文件命名：`{ComponentName}.spec.js`，与组件同目录或放在 `__tests__/` 下。

### 3.9 提交前检查

1. `npm run lint` — ESLint 检查通过，零报错。
2. `npm run test` — 单元测试全部通过。
3. 两项都无报错后再提交代码。
