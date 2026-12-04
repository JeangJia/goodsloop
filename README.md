# GoodsLoop 校园闲置物品共享与循环利用系统

面向校园物品借用的共享平台：学生发布闲置 → 管理员审核 → 按时间段预约 → 物主确认借出 → 归还 → 异常登记 → 记录查询与统计。

采用**用户端 + 管理端**双前端架构，两端相互独立、共用同一后端与数据库。

## 双端架构

| 端 | 工程 | 端口 | 访问入口 | 职责 |
| --- | --- | --- | --- | --- |
| 用户端 | `GoodsLoop-frontend` | 5173 | http://localhost:5173 | 注册登录、物品广场、详情预约、我的共享 |
| 管理端 | `GoodsLoop-admin` | 5174 | http://localhost:5174 | 物品审核、借用/异常记录、统计看板、用户与分类管理 |
| 后端 | `GoodsLoop-backend` | 8080 | http://localhost:8080 | `/user/**` 与 `/admin/**` 两套接口 |

两端使用**独立登录接口与独立令牌**：

- 用户端：`POST /user/auth/login`，学生注册 `POST /user/auth/register`
- 管理端：`POST /admin/auth/login`，仅 `ADMIN` 角色可登录
- 其余 `/user/**` 需要登录；`/admin/**` 需要管理员角色，否则返回 401 / 403

## 技术栈

- 后端：Spring Boot 3.3.5、Java 21、Maven 多模块、MyBatis-Plus 3.5.7、Druid、JWT 0.12.6、Knife4j 4.5.0、MySQL 8
- 前端：Vue 3.5、TypeScript、Vite 8、Element Plus、Pinia、Vue Router、Axios、ECharts
- 数据库：`goodsloop`（7 张业务表、11 个外键关联、初始化数据）

## 目录

```
GoodsLoop/
├── db.sql                    # 建库建表 + 初始化数据
├── GoodsLoop-backend/        # gl-common / gl-pojo / gl-server
│   └── TESTING.md            # 测试用例与自动化测试说明
├── GoodsLoop-frontend/       # 用户端 Vue3（5173）
└── GoodsLoop-admin/          # 管理端 Vue3（5174）
```

## 快速启动

### 1. 数据库

```bash
mysql -uroot -p < db.sql
```

脚本会重建 `goodsloop` 库，并写入管理员、学生、分类、10 件物品、12 条借用记录、3 条异常记录、5 条收藏与 7 条站内通知。

### 2. 后端

复制 `GoodsLoop-backend/gl-server/src/main/resources/application-dev.example.yml` 为 `application-dev.yml`，填写本地数据库账号密码（该文件已被 `.gitignore` 忽略，不会提交到仓库），然后：

```bash
cd GoodsLoop-backend
mvn clean package -DskipTests
java -jar gl-server/target/gl-server-1.0-SNAPSHOT.jar
```

- 接口地址：http://localhost:8080
- 接口文档（Knife4j）：http://localhost:8080/doc.html

### 3. 用户端

```bash
cd GoodsLoop-frontend
npm install
npm run dev
```

访问 http://localhost:5173。

### 4. 管理端

```bash
cd GoodsLoop-admin
npm install
npm run dev
```

访问 http://localhost:5174。

两端均通过 Vite 代理将 `/api`、`/uploads` 转发到 `http://localhost:8080`。

## 初始账号

导入 `db.sql` 时会创建 1 个管理员账号与 4 个学生账号，初始账号与密码见脚本内的初始化数据。
首次登录后请及时修改密码。学生账号与令牌无法访问管理端，管理员账号与令牌也无法访问用户端。

## 关键业务规则实现

1. **预约时段不重叠**：`BorrowServiceImpl#reserve` 在事务内先执行 `SELECT ... FOR UPDATE` 锁定物品行，再用半开区间 `start_time < #{endTime} AND end_time > #{startTime}` 统计冲突，保证并发下同一物品的预约串行执行，不同物品互不阻塞。
2. **合法状态转换**：`BorrowStatus` 枚举集中承载 `待借出 → 借用中 → 已归还`、`待借出 → 已取消/已驳回` 的流转判断；所有写操作使用条件更新并校验影响行数，防止并发双写。
3. **借出/归还同事务**：`lend`、`returnItem` 在同一个 `@Transactional` 内更新借用记录与物品状态，任一步影响行数为 0 即抛异常回滚。
4. **取消释放占用**：取消仅允许待借出状态，置为已取消后不再参与重叠统计，时段自动释放。
5. **删除保护**：存在待借出/借用中记录（或物品处于借出中）时禁止删除，其余情况执行逻辑删除。
6. **异常与逾期**：借用双方可登记异常，管理员处理；每日 1:00 定时扫描逾期借用并幂等写入逾期异常。
7. **文件上传**：`POST /user/upload` 校验图片类型与 5MB 大小限制，保存到 `./uploads/`，通过 `/uploads/**` 静态映射访问。
8. **登录态安全**：每次请求校验账号状态与令牌版本；禁用账号、重置密码或修改密码后历史令牌立即失效，退出登录后令牌加入黑名单。JWT 秘钥可通过 `GL_JWT_SECRET` 环境变量覆盖。
9. **隐私保护**：物品详情中的物主手机号仅对物主本人和管理员完整展示，其他用户看到脱敏号码。
10. **物品收藏**：`item_favorite` 通过 `(user_id, item_id)` 唯一键保证收藏幂等；详情返回收藏人数与当前用户收藏状态，收藏页仅展示仍处于可借/借出中的物品。
11. **站内通知**：审核结果、预约、借出、归还、异常登记/处理、逾期扫描均写入 `user_notification`；通知在业务事务提交后发送，失败不影响主业务，并支持未读数、单条已读和全部已读。
12. **注册与个人资料**：注册必填用户名、姓名、手机号、身份证号、密码和确认密码，邮箱选填；身份证号唯一。注册成功后只返回登录页，不自动登录。真实姓名和手机号作为身份信息不可修改，个人中心支持昵称、邮箱和密码维护；修改密码后令牌版本提升，需要重新登录。学生可凭登录密码注销账号，账号及其物品、借用/异常记录、收藏、通知会一并删除；借用人注销时其正在借用的物品恢复为可借。

## 页面

**用户端（5173）**

- 登录 / 学生注册：用户名、姓名、手机号、身份证号、密码/确认密码必填，邮箱选填
- 物品广场：搜索、分类、状态、排序、分页
- 物品详情与时段预约，支持收藏/取消收藏，开始/结束时间分别选择
- 个人信息：左侧展示真实姓名/身份证，右侧单列维护昵称、邮箱，支持修改密码并重新登录；可凭密码注销账号
- 我的收藏：收藏物品列表与分页
- 消息通知：未读角标、最近消息、通知中心、全部已读
- 我的共享：我的借用 / 我出借的 / 我发布的 / 异常记录

**管理端（5174）**

- 管理员登录（独立入口）
- 管理端布局：Element Plus Splitter 左右分栏，侧栏宽度可拖拽调整，窄屏自动切换抽屉菜单
- 工作台：聚合待审核物品、待确认借出、待处理异常、用户/分类概况和全部模块快捷入口
- 物品审核：通过 / 驳回并填写理由
- 借用记录：多条件查询、确认借出/归还、异常处理
- 统计看板：指标卡、月度趋势、热门 TOP5、异常率
- 用户管理：查询、启用/禁用、重置密码
- 分类管理：按排序号单列展示，新增、编辑、启用/停用、删除保护

## 测试

```bash
cd GoodsLoop-backend
mvn test
```

当前 11 个测试类、53 个 JUnit 5 测试全部通过；38 条正常/异常/边界用例见 `GoodsLoop-backend/TESTING.md`。
