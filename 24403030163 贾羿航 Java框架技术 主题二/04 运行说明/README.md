# GoodsLoop 运行说明

校园闲置物品共享系统（Java 框架技术 · 主题二）
学号：24403030163 贾羿航

GoodsLoop 由三部分组成：

| 模块 | 说明 | 端口 |
| --- | --- | --- |
| GoodsLoop-backend | Spring Boot 3.3.5 多模块 Maven 后端（gl-common / gl-pojo / gl-server） | 8080 |
| GoodsLoop-frontend | 用户端前端（发布物品、预约借用、收藏、通知） | 5173 |
| GoodsLoop-admin | 管理端前端（物品审核、用户管理、交接工作台、统计分析） | 5174 |

---

## 一、环境与依赖版本（本机实测）

| 组件 | 版本 | 备注 |
| --- | --- | --- |
| JDK | 21.0.10 LTS | 父 pom `<java.version>21</java.version>` |
| Apache Maven | 3.9.16 | 后端构建 |
| MySQL | 8.0.46 | 数据库，utf8mb4 / InnoDB |
| Spring Boot | 3.3.5 | 父 pom 继承 spring-boot-starter-parent |
| MyBatis-Plus | 3.5.7 | mybatis-plus-spring-boot3-starter |
| Druid 连接池 | 1.2.23 | 数据源 |
| PageHelper | 2.1.0 | 物理分页 |
| fastjson2 | 2.0.53 | JSON 处理 |
| commons-lang | 2.6 | 工具类 |
| knife4j | 4.5.0 | 在线 API 文档 |
| Node.js / npm | 24.14.0 / 11.9.0 | 前端构建 |
| Vue | 3.5.x（^3.5.42） | 两端前端 |
| Element Plus | 2.14.x（^2.14.9） | UI 组件库 |
| axios | 1.x（^1.22.0） | HTTP 客户端 |
| Vite | 8.x（^8.2.2） | 前端构建工具 |
| TypeScript | 6.0.x（~6.0.0） | 前端类型支持 |

> 前端精确版本以各项目 `package.json` 为准；后端依赖版本以 `GoodsLoop-backend/pom.xml` 为准。

## 二、目录结构

```
02 源代码/
├─ README.md                     项目说明文档
├─ GoodsLoop-backend/            后端（父 pom + 三个子模块）
│   ├─ gl-common/                公共模块（Result 统一响应、JWT、摘要/分页工具等）
│   ├─ gl-pojo/                  实体 Entity / DTO / VO
│   ├─ gl-server/                主服务（Controller / Service / Mapper、配置文件、JUnit 单元测试）
│   └─ TESTING.md                后端测试说明文档
├─ GoodsLoop-frontend/           用户端前端源码（Vite + Vue3 + Element Plus）
├─ GoodsLoop-admin/              管理端前端源码
└─ integration-test.ps1          端到端集成回归脚本（54 项检查）

03 数据库/
├─ db.sql                        全量初始化脚本（可重复执行）
└─ migrations/                   增量迁移脚本（仅旧库升级用）
```

提交包内不包含 `target/`、`node_modules/`、`dist/`、`.idea/`、日志文件及任何真实密码/密钥，均可由构建命令重新生成。

## 三、数据库初始化

以具备建库权限的账号执行（示例使用 root）：

```bash
mysql -uroot -p < db.sql
```

或在 MySQL 客户端中：`source 路径/db.sql`。

说明：

- `db.sql` 自包含、可重复执行：先 DROP 再重建 `goodsloop` 库，创建全部 12 张表
  （sys_user、item_category、share_item、item_comment、borrow_record、abnormal_record、
  item_favorite、user_notification、admin_operation_log、borrow_review、handover_staff、
  handover_record），并插入初始演示数据：11 个账号、8 个物品分类、20 件物品、21 条借用记录，
  以及相应的异常记录、收藏、通知与物品评论/回复数据。
- **全新部署只需执行 `db.sql`**；`migrations/` 下的脚本仅供"交接功能上线前建的旧库"做增量升级，
  新库不要执行。
- 账号密码在库中以 MD5 存储，初始测试账号密码均为 `123456`。

## 四、后端配置

配置文件位置：`GoodsLoop-backend/gl-server/src/main/resources/`

1. `application.yml`（随包提供，不含敏感信息）：端口 8080、Druid/MyBatis-Plus/Jackson/knife4j 配置；
   数据源账号密码使用占位符 `${gl.datasource.*}`，JWT 密钥使用环境变量
   `${GL_JWT_SECRET:goodsloop}`（未设置环境变量时使用默认值，仅限本地开发）。
2. 配置数据库连接：将同目录下的 `application-dev.example.yml` 复制为 `application-dev.yml`，
   填写本地 MySQL 的 username / password（host、port、database 默认 localhost:3306/goodsloop）：

   ```powershell
   copy application-dev.example.yml application-dev.yml
   # 然后编辑 application-dev.yml，把 password 改成本地 MySQL 密码
   ```

   `application-dev.yml` 含真实密码，不应提交到版本库（提交包中已排除，只附 example 模板）。
3. 可选：设置环境变量 `GL_JWT_SECRET` 覆盖 JWT 签名密钥。
4. 文件上传目录 `./uploads/`（相对后端工作目录）首次启动自动创建，无需手工建立。

## 五、启动步骤

### 1. 后端

```powershell
cd GoodsLoop-backend
mvn clean package -DskipTests
java -jar gl-server\target\gl-server-1.0-SNAPSHOT.jar
```

也可在 IDE（JDK 21）中直接运行 `gl-server` 模块的 `GoodsLoopApplication` 主类。

启动后验证：

- 在线 API 文档（knife4j）：http://localhost:8080/doc.html
- 登录接口示例：`POST http://localhost:8080/admin/auth/login`，
  请求体 `{"username":"admin","password":"123456","role":"ADMIN"}`，
  成功返回 `code=1`，响应 header 与后续请求 header 中的令牌名为 `token`（裸 JWT，无 Bearer 前缀）。

### 2. 用户端前端（端口 5173）

```powershell
cd GoodsLoop-frontend
npm install
npm run dev
```

访问 http://localhost:5173 。

### 3. 管理端前端（端口 5174）

```powershell
cd GoodsLoop-admin
npm install
npm run dev
```

访问 http://localhost:5174 。

两端 `vite.config.ts` 均已配置代理：`/api` 与 `/uploads` 转发到 `http://localhost:8080`
（`/api` 前缀会被重写去掉），因此后端无需额外 CORS 配置，前后端联调开箱即用。

## 六、测试账号

| 账号 | 密码 | 角色 | 使用端 |
| --- | --- | --- | --- |
| admin | 123456 | ADMIN | 管理端（登录时需选择 ADMIN 角色） |
| lisiyuan | 123456 | STUDENT | 用户端 |
| wangyutong | 123456 | STUDENT | 用户端 |
| chenhaoran | 123456 | STUDENT | 用户端 |
| zhaomin | 123456 | STUDENT | 用户端 |
| handover | 123456 | HANDOVER | 管理端（交接员工作台，登录时选择 HANDOVER 角色） |
| linyue | 123456 | STUDENT | 用户端 |
| zhoukaifeng | 123456 | STUDENT | 用户端 |
| sunmengqi | 123456 | STUDENT | 用户端 |
| hejunyi | 123456 | STUDENT | 用户端 |
| qiaoxinru | 123456 | STUDENT | 用户端 |

注：linyue、zhoukaifeng、sunmengqi、hejunyi、qiaoxinru 为扩展演示账号，用于呈现更丰富的借用与评论数据。

## 七、测试执行命令

### 1. 后端单元测试（JUnit 5）

```powershell
cd GoodsLoop-backend
mvn test
```

覆盖借用状态流转、JWT 与令牌黑名单、交接服务、物品/分类/收藏/评论/评价/通知/统计服务、
摘要与分页工具等（15 个测试类、78 个测试方法，全部通过；明细见 `GoodsLoop-backend/TESTING.md`）。

### 2. 端到端集成回归（54 项检查）

前提：后端已启动（8080）、数据库已用 `db.sql` 初始化。

```powershell
cd 02 源代码
# 先编辑 integration-test.ps1 开头，把 $mysqlPwd 改为本地 MySQL root 密码
powershell -ExecutionPolicy Bypass -File integration-test.ps1
```

脚本依次验证：注册/登录/改密/注销、物品发布与审核、预约与借出确认（交接码生成）、
归还、异常登记、收藏、通知、管理端各页面数据、交接员角色权限边界等，
结束时输出 `pass/fail` 统计，全部通过即链路完好。
脚本中不包含真实数据库密码（`$mysqlPwd` 为占位符，运行前自行填写）。

### 3. 交接业务流程的手工验证路径

交接员档案（handover_staff）与交接记录（handover_record）由系统在运行时产生，初始库不带数据：

1. 管理端用 admin 登录 → 交接工作台创建交接员档案（`POST /admin/handover/staff`）；
2. 用户端预约物品 → 管理员确认借出，系统生成 6 位交接码；
3. 交接员用 handover 账号登录管理端 → 凭交接码执行借出交接
   （`POST /admin/handover/{borrowId}/{action}`），归还同理；
4. 交接历史可在管理端查看（`GET /admin/handover/history`）。

## 八、备注

- 接口统一响应约定：`code=1` 成功、`code=0` 失败；分页结果字段为 `records`。
- 令牌放在名为 `token` 的请求 header 中（裸 JWT 字符串）。
- 初始数据中的物品/借用记录为演示与回归测试用途，日期为 2026 年学期内时间。