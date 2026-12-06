# SPEC-Driven Development 约束文档
- 参考 Notion Page ID: 37d0ec7a4b9280bd8c84c922f57f6d3e

# 全局研发环境与行为准则
- 参考 Notion Page ID: 37d0ec7a4b928005aee8d863af5b2518

# 开源车联网研发与行为准则
- 参考 Notion Page ID: 37d0ec7a4b92802d8915c7c310e24486

# 当前项目需求文档
- 参考 Notion Page ID: 42d0ec7a4b92808ba88ac46e688fb757
- 变更记录 Notion Page ID: 42d0ec7a4b9280a782d7e3cf54c67ab3

# 当前项目设计文档
- 参考 Notion Page ID: 42d0ec7a4b9280638c8feab4a81ae745
- 变更记录 Notion Page ID: 42d0ec7a4b92807c9d25d910a5b5a3e2

# 当前项目系统架构文档
- 参考 Notion Page ID: 42d0ec7a4b9280ab899ed1e30cdbf3fc

# 当前项目功能架构文档
- 参考 Notion Page ID: 42d0ec7a4b9280edb1ddd755bb12b3fe

# 当前项目数据库文档
- 参考 Notion Page ID: 42d0ec7a4b928040a882f31a4b5dbc80

# 当前项目错误码文档
- 参考 Notion Page ID: 42d0ec7a4b9280d4b526d86b7626155b

# graphify

This project has a graphify knowledge graph at graphify-out/.

Rules:
- Before answering architecture or codebase questions, read graphify-out/GRAPH_REPORT.md for god nodes and community structure
- If graphify-out/wiki/index.md exists, navigate it instead of reading raw files
- For cross-module "how does X relate to Y" questions, prefer `graphify query "<question>"`, `graphify path "<A>" "<B>"`, or `graphify explain "<concept>"` over grep — these traverse the graph's EXTRACTED + INFERRED edges instead of scanning files
- After modifying code files in this session, run `graphify update .` to keep the graph current (AST-only, no API cost)
