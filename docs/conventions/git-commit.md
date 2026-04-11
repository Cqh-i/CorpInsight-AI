# Git 提交规范

本项目遵循 [Conventional Commits](https://www.conventionalcommits.org/) 规范。

---

## 提交格式

```
<type>(<scope>): <description>

[optional body]

[optional footer(s)]
```

### 各部分说明

| 部分 | 必填 | 说明 |
|------|------|------|
| `type` | 是 | 提交类型，见下方列表 |
| `scope` | 否 | 影响范围，如 `frontend`、`api`、`docs` |
| `description` | 是 | 简短描述变更内容 |
| `body` | 否 | 详细说明变更原因和内容 |
| `footer` | 否 | 关联 issue、标注 Breaking Change 等 |

---

## 提交类型（type）

| 类型 | 说明 | 示例 |
|------|------|------|
| `feat` | 新增功能 | `feat(api): add company snapshot endpoint` |
| `fix` | 修复缺陷 | `fix(pdf): correct pie chart alignment` |
| `docs` | 文档变更 | `docs: add git commit convention` |
| `style` | 代码格式（不影响逻辑） | `style(frontend): fix indentation` |
| `refactor` | 重构（不新增功能、不修复缺陷） | `refactor(service): extract logo fetcher` |
| `test` | 测试相关 | `test(ai): add prompt parsing tests` |
| `chore` | 构建/工具/辅助变更 | `chore: update .gitignore` |
| `build` | 构建系统或依赖变更 | `build(maven): add itext dependency` |
| `ci` | CI/CD 配置变更 | `ci: add GitHub Actions workflow` |
| `perf` | 性能优化 | `perf(logo): cache downloaded images` |
| `revert` | 回退之前的提交 | `revert: revert feat(api) commit abc123` |

---

## 规则

1. **标题（subject）不超过 50 个字符**
2. **提交信息统一使用英文**（标题、正文、页脚）
3. 标题使用祈使语气（如 `add` 而非 `added` 或 `adds`）
4. 标题首字母小写，结尾不加句号
5. 正文（body）每行不超过 72 个字符
6. Breaking Change 在页脚以 `BREAKING CHANGE:` 标注，或在类型后加 `!`

---

## 示例

### 简单提交

```
feat(frontend): add theme toggle component
```

### 带正文的提交

```
fix(docx): fix logo image scaling in table cells

Logo images were stretched when inserted into the DOCX
table layout. Now uses fixed width with aspect ratio
preserved.
```

### Breaking Change

```
feat(api)!: change generate endpoint request format

BREAKING CHANGE: request body now requires "language"
field. Previously defaulted to English.
```

---

## Scope 参考

| Scope | 说明 |
|-------|------|
| `frontend` | Vue 前端 |
| `api` | REST API / Controller |
| `service` | 后端业务逻辑 |
| `ai` | DeepSeek AI 集成 |
| `logo` | Logo 获取服务 |
| `chart` | 饼图生成 |
| `pdf` | PDF 文档生成 |
| `docx` | DOCX 文档生成 |
| `pptx` | PPTX 文档生成 |
| `docs` | 项目文档 |
| `config` | 配置文件 |

> Scope 列表会随项目发展更新，无需严格限制，但建议保持一致性。
