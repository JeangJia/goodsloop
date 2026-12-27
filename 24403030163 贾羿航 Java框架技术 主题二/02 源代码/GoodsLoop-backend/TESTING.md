# 后端测试说明

## 一、自动化测试（JUnit 5）

执行命令：

```bash
cd GoodsLoop-backend
mvn test
```

当前结果：**16 个测试类、83 个测试方法全部通过**（Failures: 0, Errors: 0）。

| 测试类 | 数量 | 覆盖点 |
| --- | --- | --- |
| `BorrowStatusTest` | 4 | 预约/借用状态机合法与非法流转、未知状态编码边界 |
| `BorrowServiceImplTest` | 19 | 时间段合法性、预约自己物品、时段冲突、逾期未还限制预约、预约成功、重复借出、借出同事务更新、物品更新失败回滚、取消已借出记录、归还申请、管理员最终归还、交接码错误拒绝归还、非管理员禁止确认归还、过期预约禁止借出与隐藏操作、已归还记录补登异常、驳回原因长度边界 |
| `ItemServiceImplTest` | 7 | 有有效预约禁止删除、无占用允许逻辑删除、驳回必填理由、非待审核不可重复审核、编辑前锁定并校验有效预约、广场默认展示可借与借出中、借出中筛选 |
| `FavoriteServiceImplTest` | 5 | 首次收藏、重复收藏幂等、不可见物品拒绝、取消收藏、收藏分页补充状态描述 |
| `ItemCommentServiceImplTest` | 9 | 发布评论去除首尾空白、空白内容拒绝、超 500 字符拒绝、不可见物品拒绝评论、物品不存在拒绝分页、评论分页挂载回复列表、回复顶层评论、回复回复归并到顶层、回复不存在或跨物品评论被拒绝 |
| `NotificationServiceImplTest` | 6 | 通知写入与内容截断、未读数、分页类型描述、越权已读拦截、单条已读、全部已读 |
| `TokenBlacklistTest` | 2 | 注销令牌失效、过期黑名单记录自动失效 |
| `CategoryServiceImplTest` | 2 | 分类下存在逻辑删除物品时禁止删除、无物品时允许删除 |
| `StatServiceImplTest` | 5 | 异常率计算、异常率上限、无归还记录除零、趋势补全六个月、TOP 数量上限 |
| `ReviewServiceImplTest` | 3 | 信用分综合计算、重复评价拒绝、非借用双方拒绝评价 |
| `AdminLogServiceImplTest` | 2 | 记录当前管理员与详情、非法分页参数规范化 |
| `HandoverServiceTest` | 9 | 停用交接员拒绝操作、借出记录交接员与检查情况、归还转交交接码、状态流转失败不写交接记录、非法动作拒绝、异常登记附带交接员信息、借出前拒绝登记异常、异常登记记录交接员ID用于统计、交接员绩效聚合（登记次数与异常上报率） |
| `ReturnReminderTaskTest` | 3 | 24 小时内到期借用向借用人推送归还提醒、已提醒记录幂等跳过、无到期记录不发送 |
| `JwtUtilTest` | 3 | 令牌签发解析、过期令牌、错误秘钥 |
| `DigestUtilTest` | 2 | 密码摘要与初始化数据一致、不同密码摘要不同 |
| `PageUtilTest` | 2 | 非法页码回退、分页大小上限 100 |

## 二、测试用例清单（正常 / 异常 / 边界）

前置条件：导入 `db.sql`，修改 `application-dev.yml` 数据库密码，启动后端（8080）。

| 编号 | 类型 | 场景 | 输入/步骤 | 预期结果 | 对应测试 |
| --- | --- | --- | --- | --- | --- |
| TC-01 | 正常 | 学生登录用户端 | `POST /user/auth/login`，lisiyuan / 123456 | `code=1`，返回 token 且 role=STUDENT | 手工 |
| TC-02 | 异常 | 密码错误登录 | `POST /user/auth/login`，lisiyuan / 000000 | `code=0`，提示“密码错误” | 手工 |
| TC-03 | 边界 | 重复用户名注册 | `POST /user/auth/register`，username=admin | `code=0`，提示“用户名已存在” | 手工 |
| TC-04 | 正常 | 发布物品 | 学生 token 调用 `POST /user/item`，填写分类、名称、成色 | 新增成功，状态为 0-待审核 | 手工 |
| TC-05 | 正常 | 管理员审核通过 | `PUT /admin/item/audit`，approved=true | 物品状态变为 1-可借 | 手工 |
| TC-06 | 异常 | 预约自己发布的物品 | 物主用自己的 token 预约该物品 | `code=0`，提示不能预约自己的物品 | `reserveRejectsOwnItem` |
| TC-07 | 边界 | 预约结束时间早于开始时间 | startTime=2026-12-10 10:00，endTime=2026-12-10 09:00 | `code=0`，提示预约时间不合法 | `reserveRejectsInvalidPeriod` |
| TC-08 | 异常 | 同一物品时段重叠预约 | 已有 11-28 09:00 ~ 12-05 18:00 的借用中记录，再预约 12-01 09:00 ~ 12-02 18:00 | `code=0`，提示时段已被预约 | `reserveRejectsOverlappingPeriod` |
| TC-09 | 正常 | 确认借出 | 物主调用 `PUT /user/borrow/{id}/lend` | 借用记录变为 1-借用中，物品变为 2-借出中，borrow_count +1 | `lendUpdatesRecordAndItem` |
| TC-10 | 异常 | 重复借出 | 对已借用中的记录再次调用 lend | `code=0`，提示状态已变更 | `lendRejectsBorrowedState` |
| TC-11 | 异常 | 删除存在有效预约的物品 | 物主删除有 PENDING 记录的物品 | `code=0`，提示存在有效预约或借用记录，无法删除 | `deleteBlockedByActiveReservation` |
| TC-12 | 正常 | 取消预约释放占用 | 借用人取消 PENDING 记录后，重新预约同一时段 | 取消成功，再次预约成功 | 手工（顺序调用） |
| TC-13 | 正常 | 确认归还 | 物主调用 `PUT /user/borrow/{id}/return` | 记录变为 2-已归还并写入 actual_return_time，物品恢复 1-可借 | `returnUpdatesRecordAndItem` |
| TC-14 | 边界 | 非物主确认归还 | 借用人调用 return 接口 | `code=0`，提示仅物主可执行 | `returnRejectsNonOwner` |
| TC-15 | 正常 | 上传图片 | `POST /user/upload` 上传 200KB 的 png | 返回 `/uploads/{uuid}.png`，可直接访问 | 手工 |
| TC-16 | 边界 | 上传超大/非法文件 | 上传 6MB 文件或 txt 文件 | 提示图片不能超过 5MB / 仅支持图片格式 | 手工 |
| TC-17 | 异常 | 学生访问管理端 | 学生 token 调用 `GET /admin/user/page` | HTTP 403 | 手工 |
| TC-18 | 边界 | 分页参数越界 | 传 pageSize=1000、page=0 | 实际 pageSize=100、page=1 | `normalizePageSize` / `normalizePage` |
| TC-19 | 正常 | 统计看板 | `GET /admin/stat/overview`、`/trend`、`/top` | 返回指标、六个月趋势、TOP5 | 手工 |
| TC-20 | 异常 | 未登录访问业务接口 | 不携带 token 调用 `/user/item/page` | HTTP 401 | 手工 |
| TC-21 | 正常 | 管理员登录管理端 | `POST /admin/auth/login`，admin / 123456 | `code=1`，role=ADMIN | 手工 |
| TC-22 | 异常 | 学生登录管理端 | `POST /admin/auth/login`，lisiyuan / 123456 | `code=0`，提示不是管理员 | 手工 |
| TC-23 | 异常 | 学生令牌访问管理端 | 学生 token 调用 `GET /admin/user/page` | HTTP 403 | 手工 |
| TC-24 | 正常 | 退出登录后旧令牌失效 | 调用 `/user/auth/logout` 后继续使用原 token | HTTP 401 | 手工 |
| TC-25 | 异常 | 管理员令牌访问用户端 | 管理员 token 调用 `GET /user/item/page` | HTTP 403 | 手工 |
| TC-26 | 正常 | 重置密码后历史令牌失效 | 管理员重置用户密码后继续使用用户原 token | HTTP 401，重新登录后正常 | 手工 |
| TC-27 | 边界 | 物品广场“全部状态”可见范围 | 学生调用 `GET /user/item/page`，不传 status | 同时返回可借与借出中物品，不返回待审核/下架/驳回 | `publicPageShowsAvailableAndLent` |
| TC-28 | 异常 | 过期未处理的预约确认借出 | 物主对 endTime 已过的 PENDING 记录调用 lend | `code=0`，提示预约时段已过期，记录与物品状态不变 | `lendRejectsExpiredReservation` |
| TC-29 | 正常 | 已归还后补登异常 | 借用人对已归还记录提交异常登记 | `code=1`，异常记录写入，接口返回 `canReportAbnormal=true` | `returnedRecordAllowsAbnormalReport` |
| TC-30 | 正常 | 退出登录服务端注销 | 用户点击退出后，再使用原 token 调用 `/user/auth/me` | 原 token 返回 HTTP 401 | 手工 |
| TC-31 | 边界 | 驳回原因超长 | 物主驳回预约时提交 256 个字符的原因 | `code=0`，提示驳回原因不能超过 255 个字符 | `rejectRejectsTooLongReason` |
| TC-32 | 正常 | 收藏与取消收藏 | 学生对可借物品收藏、取消收藏，再查看详情 | 详情收藏人数与 `favorited` 同步变化，收藏页显示该物品 | `addCreatesFavorite` / `removeDeletesFavorite` |
| TC-33 | 边界 | 重复收藏同一物品 | 连续两次收藏同一物品 | 第二次保持幂等，不产生重复记录 | `addIsIdempotent` |
| TC-34 | 正常 | 预约后通知物主 | 学生提交预约后查看物主未读数与最新通知 | 未读数增加，标题为“收到新的借用预约” | `sendInsertsNotification` + 手工 |
| TC-35 | 异常 | 越权读取他人通知 | 用户 A 调用 `PUT /user/notification/{B的通知ID}/read` | `code=0`，提示通知不存在 | `markReadRejectsOtherUser` |
| TC-36 | 正常 | 注册后回到登录页 | 提交完整注册信息 | 提示注册成功，切换到登录表单，不保存令牌、不进入物品广场 | 手工 |
| TC-37 | 正常 | 资料锁定与修改密码 | 提交带篡改真实姓名/手机号的资料；再修改密码 | 真实姓名/手机号不变；改密后旧 token 返回 401，新密码可登录 | 手工 + 接口回归 |
| TC-38 | 正常 | 注销账号级联清理 | 输入登录密码确认注销；物主与借用人各验证一次 | 账号、物品、借用/异常记录、收藏、关联通知均删除；借用人注销后物品恢复可借；旧 token 返回 401 | 手工 + 接口回归 |
| TC-39 | 边界 | 学号唯一校验 | 用已存在的学号注册新账号 | `code=0`，提示“该学号已注册” | 手工 |
| TC-40 | 异常 | 逾期未还限制新预约 | 用户存在借用中且 endTime 已过的记录，再提交新预约 | `code=0`，提示存在逾期未归还的借用；归还后恢复 | `reserveRejectsOverdueBorrower` |
| TC-41 | 正常 | 异常图片凭证 | 登记异常时上传图片，管理员查看异常列表与处理弹窗 | 图片保存、缩略图展示并可预览 | 手工 + 接口回归 |
| TC-42 | 正常 | 我的借用隐藏已归还 | 借用人存在已归还记录，再查询 `/user/borrow/my` | 已归还记录不返回，分页总数同步减少；已归还统计仍可单独查询 | 手工 + 接口回归 |
| TC-43 | 正常 | 两步归还 | 借用双方发起归还确认，再由管理员确认 | 先进入待确认归还、物品仍借出中；管理员确认后变已归还并恢复可借 | `requestReturnChangesStatus` + 手工 |
| TC-44 | 正常 | 所有物品搜索与下架 | 管理员按物品名/物主搜索，筛选后下架可借物品 | 返回匹配单列物品，详情与审核可用，下架后状态为已下架 | 手工 + 接口回归 |
| TC-45 | 正常 | 交接地点与交接码 | 预约时快照取还地点，物主确认借出生成 6 位交接码 | 借用记录返回取还地点和交接码，借出通知携带交接码 | 手工 + 接口回归 |
| TC-46 | 正常 | 双向评价与信用 | 已归还记录的借用双方互相评价，查看信用档案 | 一次评价后不可重复；信用分随评分/逾期/异常动态变化 | 手工 + 接口回归 |
| TC-47 | 正常 | 管理员操作日志 | 管理员执行审核、下架、确认归还、分类、用户等操作后查看日志页 | 日志记录管理员、动作、对象、详情并支持筛选 | 手工 + 接口回归 |
| TC-48 | 异常 | 交接码核验 | 管理员最终确认归还时输入错误/正确交接码 | 错误码拒绝归还并提示核对，正确码完成归还 | 接口回归 |
| TC-49 | 正常 | 异常责任方与信用 | 管理员处理异常时指定责任方，再查看双方信用档案 | 仅责任方异常数+1并扣分，上报人不受影响 | 手工 + 接口回归 |
| TC-50 | 正常 | 物主信用与历史入口 | 查看物品详情物主信用/最近评价；查看收到评价；开关已归还历史 | 详情返回信用分与评价；收到评价分页；历史开关可展示已归还记录 | 手工 + 接口回归 |
| TC-51 | 正常 | 物品评论发布与列表 | 物品详情页左侧输入评论并发布；查看空内容与超长内容提示 | 评论按时间倒序展示并带“物主”标记；空内容、超 500 字符与已下架物品提交均被拒绝 | `ItemCommentServiceImplTest` + 接口回归 |
| TC-52 | 正常 | 评论回复 | 点击顶层评论或某条回复的“回复”按钮，输入内容发布 | 回复挂在该顶层评论下方按时间正序展示；回复某条回复时归并到同一顶层评论并标注“回复 @某某”；回复其他物品或不存在的评论被拒绝 | `ItemCommentServiceImplTest` + 手工 |
| TC-53 | 正常 | 归还提醒 | 借用中记录的约定归还时间在 24 小时内，等待提醒任务运行后查看借用人通知 | 借用人收到“归还提醒”通知，重复运行任务不重复发送 | `ReturnReminderTaskTest` + 手工 |
| TC-54 | 正常 | 交接员绩效统计 | 交接工作台登记借出/归还并上报异常后，打开“绩效统计”页签 | 每位交接员展示登记借出/归还次数、登记异常次数与异常上报率 | `HandoverServiceTest#aggregatesStaffPerformanceStats` + 手工 |
| TC-55 | 正常 | 借用记录导出 CSV | 管理端借用记录页设置筛选条件后点击“导出 CSV” | 按当前筛选导出带 BOM 的 UTF-8 CSV，Excel 打开不乱码，字段含物品/双方/时段/状态/逾期 | 手工 + 接口回归 |
