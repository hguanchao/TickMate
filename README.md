# TickMate

面向景点门票场景的对话式智能购票平台。LLM 负责理解与表达，规则引擎与数据库负责"不出错"。

- 技术基线：Java 21 + Spring Boot 4 + Spring AI / Spring AI Alibaba + Vue 3（与 Matps 对齐）
- 核心能力：对话查票/政策 RAG/规则比价/HITL 订单流/退改/MCP Server
- 关联项目：Matps（多智能体旅行规划系统）；本项目提供 MCP Server，外部调用方接入需另行配置

## 文档

- [需求文档](document/需求文档.md)（v0.1，M1 动工前冻结第 17 章待确认事项）
- [代码阅读指南](document/代码阅读指南.md)（新人阅读顺序、主流程和依赖规则）

## 系统架构

```mermaid
flowchart LR
    subgraph FE["web 前端（Vue 3 + TS + Element Plus，同 Matps 工程化骨架）"]
        UI["对话购票台 ticket/Chat<br/>SSE + 预览卡/订单卡 + 政策引用"]
        MGMT["订单/订阅/政策/评测<br/>ticket/{Order,Subscription,Policy,Eval}"]
        SYS["system 9 页 CRUD<br/>用户/角色/菜单/租户…"]
    end

    subgraph BE["server（Java 21 单体多模块）"]
        CHAT["ChatService<br/>SSE 会话编排"]
        AGENT["ScenicTicketAgent<br/>ReactAgent（Spring AI Alibaba）"]
        TOOLS["工具层 @Tool<br/>查询/政策/比价/预览/退改/订阅"]
        RULE["规则引擎<br/>计价/组合/节假日/退改（ADR-005）"]
        ORDER["订单服务<br/>幂等+重算+行锁+状态机"]
        RAG["政策 RAG<br/>pgvector 检索 + 强制引用"]
        EVAL["评测引擎<br/>50 题回归/判分/报告导出"]
        SUB["放票订阅<br/>每分钟扫描（只提醒不代抢）"]
        MCP["MCP Server<br/>X-API-Key 鉴权"]
    end

    DB[("PostgreSQL 16 + pgvector")]
    REDIS[("Redis")]
    LLM["DashScope 兼容端点<br/>qwen-plus / text-embedding-v4"]
    MATPS["Matps 多智能体旅行规划"]

    UI --> CHAT --> AGENT --> TOOLS
    TOOLS --> RULE
    TOOLS --> RAG
    TOOLS --> ORDER
    TOOLS --> SUB
    ADMIN --> EVAL
    ADMIN --> ORDER
    AGENT --> LLM
    RAG --> DB
    ORDER --> DB
    RULE --> DB
    CHAT --> REDIS
    MATPS -- "MCP（Streamable HTTP + API Key，只读+预览 HITL）" --> MCP --> TOOLS
    SUB -- "扫描 ts_session 放票" --> DB
```

## 目录结构

```text
TickMate/
├── document/                        # 需求文档、建表脚本、政策文档样例
│   ├── pgsql/                       # tickmate.sql（sys_*）+ tickmate_business.sql（ts_*）+ 种子/评测数据（PostgreSQL 方言）
│   └── rag-docs/                    # 政策文档初始化样例；生产以 ts_policy_doc 数据库记录为事实来源
├── server/                          # Maven 多模块后端（单体架构，无 Gateway/Nacos/Feign，ADR-001）
│   ├── pom.xml                      # 父 pom：Spring Boot 4.0.9 / Spring AI 2.0.3 / Spring AI Alibaba 2.0.3.0
│   ├── tickmate-common/             # 通用层（自 Matps 脚手架迁移并重命名，拼写修正 secutiry→security）
│   │   ├── tickmate-common-core     # R/HttpStatus/异常/常量/TraceContext/JsonUtil/CryptoUtil
│   │   ├── tickmate-common-cache    # RedisUtil/CacheUtil/@Idempotent/@RateLimit
│   │   ├── tickmate-common-jdbc     # BaseEntity/IService/Page/@DataScope/Mybatis-Plus 配置
│   │   ├── tickmate-common-web      # WebAutoConfiguration/ExceptionAdviceHandler/TraceIdFilter/Swagger
│   │   └── tickmate-common-security # AuthFilter/AuthUtil（AES 随机令牌 + Redis 会话）
│   └── tickmate-platform/           # 业务层
│       ├── tickmate-platform-api    # 契约层：system 域 entity/DTO/VO（RBAC）+ 业务域契约
│       └── tickmate-platform-biz    # TickMateApplication + system（登录/RBAC）+ ticket 业务（Agent/RAG/订单）
├── document/pgsql/                  # PostgreSQL 版 SQL（tickmate.sql sys_* 表 + tickmate_business.sql ts_* 表 + 种子/评测数据）
└── web/                             # Vue 3 + TS + Vite + Element Plus 前端（工程骨架自 Matps 迁移，CSS 变量前缀 --tk-）
    ├── src/view/ticket/             # 业务五页：Chat（SSE 对话购票台）/ Order / Subscription / Policy / Eval
    ├── src/view/system/             # 系统九页 CRUD（自 Matps 复用，后端接口同构）
    └── legacy/                      # M2~M4 旧原生单页归档（index.html / admin.html）
```

业务代码按单向依赖组织：`Controller/Tool/JobHandler -> Application/UseCase -> 领域规则与基础设施`。
具体阅读顺序和新增流程规范见[代码阅读指南](document/代码阅读指南.md)。

## 本地运行

```bash
# 0. 前置：PostgreSQL 16+ 需安装 pgvector 扩展（Windows 可用 pgvector 安装包或 EDB 镜像）
#    首次启动会自动 CREATE EXTENSION vector 并建 vector_store 表（initialize-schema=true）

# 1. 初始化数据库（PostgreSQL，按顺序执行）
psql -U postgres -c "CREATE DATABASE tickmate ENCODING 'UTF8'"
psql -U postgres -d tickmate -f document/pgsql/tickmate.sql
psql -U postgres -d tickmate -f document/pgsql/sys_menu_data.sql
psql -U postgres -d tickmate -f document/pgsql/sys_region_data.sql
psql -U postgres -d tickmate -f document/pgsql/tickmate_business.sql
# 已有数据库升级（全新初始化执行了新版 tickmate_business.sql 时无需重复执行）
psql -U postgres -d tickmate -f document/pgsql/upgrade_concurrency_v1.sql
psql -U postgres -d tickmate -f document/pgsql/tickmate_seed.sql
psql -U postgres -d tickmate -f document/pgsql/tickmate_eval_seed.sql

# 2. 配置大模型（DashScope OpenAI 兼容端点，环境变量注入）
#    AI_API_KEY=sk-xxx（必填）；AI_CHAT_MODEL=qwen-plus / AI_EMBEDDING_MODEL=text-embedding-v4 可选

# 3. 编译与启动
cd server
mvn -DskipTests compile          # 编译
mvn spring-boot:run -pl tickmate-platform/tickmate-platform-biz   # 启动（端口 9202）
# 首次检索或发布政策后由持久化 Worker 构建版本化索引，完成后再原子切换活动版本
```

- 数据库：PostgreSQL `127.0.0.1:5432/tickmate`（业务表 + pgvector 向量库，配置在 `tickmate-platform-biz/src/main/resources/application.yml`）
- Redis：`127.0.0.1:6379`（缓存 + 会话）
- 接口文档：启动后访问 `http://localhost:9202/swagger-ui.html`

## 订单与 MCP（M3）

**订单流（HITL 三段式，模型无法自行扣款）**

1. 对话中 Agent 调 `preview_order` 工具 → 服务端规则引擎生成预览卡（SSE `card` 事件推送前端）；
2. 用户在前端预览卡填写实名游客并点"确认下单"→ 直调 `POST /api/order/confirm`
   （不经模型：数据库幂等记录原子抢占、预览单条件更新防重复消费、服务端重新计价比对快照、
   逐明细扣减精确场次并写入库存预占流水、证件号 AES 加密落库）；
3. `POST /api/order/mockPay` 模拟支付；15 分钟未支付由定时任务关闭并回滚库存；
   退改 `POST /api/order/{orderNo}/refund?action=CANCEL|REFUND` 按档位（≥1 天 100%、当天 50%、不可退 0%）计算。

超时清理、放票扫描等后台任务写入 `ts_job`，各实例通过 `FOR UPDATE SKIP LOCKED` 竞争领取，
任务失败按退避时间重试；订单状态迁移全部使用条件更新，重复取消/退款不会重复释放库存。

**MCP Server（供 Matps 等外部智能体接入）**

- 端点：`/mcp`（Spring AI `STATELESS` Streamable HTTP，可三实例无粘滞调用）
- 鉴权：请求头 `X-API-Key: <tickmate.mcp.api-key>`（生产通过环境变量 `TICKMATE_MCP_API_KEY` 注入，未配置时拒绝访问）
- 工具：`mcp_search_scenic_tickets` / `mcp_compare_ticket_combos` / `mcp_preview_order`
- 安全边界：MCP 通道只暴露只读查询 + 预览，写操作止步于预览单（HITL），确认下单必须回到 TickMate 前端完成；
  预览单归属 `tickmate.mcp.binding-user-id` 绑定的服务账号

## 管理台与评测（M4）

- 管理页面（Vue 前端）：评测报告（ticket/Eval）+ 知识管理（ticket/Policy），旧原生 admin.html 已归档至 web/legacy
- 评测：`POST /api/eval/run` 写入持久化任务队列跑 50 题评测集（ts_eval_case）→ 答案要点全命中判 pass、
  期望 source_url 命中政策工具 citations 判引用命中 → 汇总 ts_eval_run / 逐题 ts_eval_result；
  报告页看指标卡与逐题明细，`GET /api/eval/run/{runNo}/export` 导出 Markdown 报告
- 知识管理：`GET/POST /api/policy/docs` 发布政策文档新版本（数据库为事实来源 + 版本自增 +
  异步构建新向量索引版本，完成后原子切换，旧版本按生效日期自动过期），`POST /rag/rebuild` 手动提交重建
- 放票订阅：对话中说"XX 有票了提醒我"（`subscribe_release` 工具，重复订阅幂等），
  定时任务每分钟扫描 ts_session 放票时间与余票，命中置 TRIGGERED 并站内提醒（只提醒不代抢）
- 对话任务：请求写入 `ts_chat_turn` 与 `ts_job`，Worker 按会话 `seq` 串行执行并持久化回答/卡片/用量；
  SSE 只订阅轮次结果，节点中断后任务可重放，前端可通过 `GET /chat/turns/{turnNo}` 恢复状态

## 里程碑

| 里程碑 | 内容 | 状态 |
| --- | --- | --- |
| M0 | 工程脚手架（common 五模块 + system RBAC/登录 + sys_* 表，自 Matps 迁移并去 Feign/Nacos） | ✅ |
| M1 | 建表 + Mock 票仓 + 查询工具 + 单测 | ✅ |
| M2 | Agent + SSE 会话 + 政策 RAG（pgvector）+ 对话购票台前端 | ✅ |
| M3 | 订单流（preview/confirm/refund + 状态机 + 行锁 + 幂等）+ MCP Server + 订单单测 | ✅（压测待真实环境） |
| M4 | 评测报告页 + 知识管理页 + 放票订阅 + 文档收尾 | ✅（评测跑分待真实环境） |
| M5 | 前端 Vue 3 工程化（参考 Matps/web：动态路由 + 多标签 + Element Plus，业务五页 + system 九页，CSS 前缀 --tk-） | ✅ |

### 前端（Vue 3）

```bash
cd web
npm install
npm run dev        # 开发（Vite 代理 → 127.0.0.1:9202）
npm run build      # 产物 dist/，可复制进 server static 由 jar 同源托管
```

## 简历素材（一句话版）

- **架构**：Spring Boot 4 + Spring AI/Spring AI Alibaba 单体多模块；LLM 只做理解与表达，
  金额/政策/退改结论全部由规则引擎与服务端工具产生（ADR-004/005 防幻觉边界）
- **Agent**：ReactAgent + 8 个 @Tool 工具（查询/政策 RAG/比价/预览/退改/订单/订阅），
  HITL 三段式下单（预览卡 → 前端确认直调 REST → 服务端重算 + 行锁扣库存），模型永远无法自行扣款
- **RAG**：pgvector 版本化索引 + 政策生效期过滤 + 强制 citations（无引用不回答），
  异步构建新版本并原子切换，管理台发布不阻塞线上检索
- **工程化**：71 个测试全绿；数据库幂等、库存预占流水、状态机 CAS 与持久化任务租约保证多实例并发安全；
  50 题评测集回归 + 准确率/引用命中率/成本报告一键导出
- **前端**：Vue 3 + TS + Vite + Element Plus 工程化骨架（动态路由 + 多标签页，复用 Matps 形态），
  SSE 对话购票台（流式渲染 + 预览卡 HITL + 政策引用折叠），构建产物由 jar 同源托管
- **生态**：MCP Server（API Key 鉴权 + 只读/预览边界）供 Matps 多智能体旅行规划系统调用

