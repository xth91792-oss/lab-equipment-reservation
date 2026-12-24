# 高校实验室设备预约 + 耗材领用系统

Java 后端项目：Spring Boot 3 + MyBatis-Plus + MySQL 8 + Redis + JWT。

**这不是商城 / 外卖 / 图书管理系统。** 场景来自真实高校实验室：设备按时间段预约、老师审批、耗材按库存领用、设备坏了走维修工单、爽约扣信用分。业务规则足够复杂，能讲清楚并发、审批流、库存和定时任务——这正是 Java 后端校招面试常问的东西。

## 功能清单

| 模块 | 功能 |
|---|---|
| 认证 | 注册 / 登录，JWT 鉴权，BCrypt 密码加密，角色 STUDENT / TEACHER / ADMIN |
| 设备 | 增删改查，按实验室 / 类型 / 状态筛选，分页 + 关键字搜索 |
| 预约 | 按时间段预约，防重复预约（Redis 锁 + DB 查重叠 + 唯一索引三层），老师审批（驳回必填理由），取消，签到 |
| 耗材 | 库存管理，领用时条件更新防超发（`stock >= quantity` 才扣减），低库存列表 |
| 维修 | 报修 → 指派 → 维修中 → 修好 → 验收；报修时设备自动置为维修中，验收后恢复可用 |
| 信用分 | 初始 100 分，爽约扣 10 分，低于 60 分禁止新建预约，变动全留痕 |
| 定时任务 | 每 10 分钟：已签到且过期 → 已完成；未签到且过期 → 爽约扣分；开始时间已过仍待审批 → 自动取消 |

## 技术栈

- Java 17，Spring Boot 3.3.5，Maven
- MyBatis-Plus 3.5.5（BaseMapper + 分页插件，无 XML）
- MySQL 8，Redis 7
- JWT（jjwt 0.12.6），BCrypt（spring-security-crypto，不引入完整 Spring Security）
- Lombok，Jakarta Validation
- Docker / docker-compose（一键起 MySQL + Redis + 应用）

## 目录结构

```
src/main/java/com/lab/reservation/
├── LabReservationApplication.java   # 启动类（开启 @EnableScheduling）
├── common/        Result.java（统一返回体）/ PageResult.java（分页）
├── config/        JwtInterceptor / WebConfig / MybatisPlusConfig / RedisConfig
├── controller/    Auth / Equipment / Reservation / Consumable / Repair / Credit / Health
├── service/       接口
├── service/impl/  实现（核心业务逻辑都在这里）
├── mapper/        继承 BaseMapper，无 XML
├── entity/        9 张表对应的实体
├── dto/           请求体（带 @Valid 校验）
├── exception/     BusinessException + GlobalExceptionHandler
├── util/          JwtUtil / CurrentUser
└── task/          ReservationTask（定时任务）
src/main/resources/
├── application.yml
└── db/schema.sql  # 建表 + 种子数据（4 个实验室、10 台设备、8 种耗材）
```

## 本地运行

### 方式一：Docker 一键启动（推荐）

```bash
docker compose up --build
# 服务：http://localhost:8080/api/health
```

首次启动会自动执行 `db/schema.sql` 建表并灌种子数据。

### 方式二：本地 Maven + 本地 MySQL / Redis

```bash
# 1. 建库并执行 src/main/resources/db/schema.sql
mysql -uroot -p < src/main/resources/db/schema.sql

# 2. 起 Redis（默认 localhost:6379，无密码）
# 3. 配置环境变量（不写真实密码进仓库）
export DB_URL='jdbc:mysql://localhost:3306/lab_reservation?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai'
export DB_USERNAME=root
export DB_PASSWORD=123456
export REDIS_HOST=localhost

# 4. 运行
mvn spring-boot:run
```

> 环境变量都有默认值（见 `application.yml`），本地开发不配也能跑；生产务必覆盖 `DB_PASSWORD` 和 `JWT_SECRET`。

## API 列表

除注册 / 登录 / 健康检查外，所有接口都要带请求头：

```
Authorization: Bearer <登录返回的 token>
```

| 接口 | 方法 | 说明 |
|---|---|---|
| `/api/health` | GET | 健康检查 |
| `/api/auth/register` | POST | 注册（role 只能 STUDENT / TEACHER） |
| `/api/auth/login` | POST | 登录，返回 token |
| `/api/auth/me` | GET | 当前登录用户信息 |
| `/api/equipment` | GET | 设备分页：`?page=1&size=10&labId=1&type=示波器&status=AVAILABLE&keyword=示波器` |
| `/api/equipment/{id}` | GET | 设备详情 |
| `/api/equipment` | POST | 新增设备（老师/管理员） |
| `/api/equipment/{id}` | PUT / DELETE | 修改 / 删除设备（老师/管理员） |
| `/api/reservations` | POST | 新建预约 |
| `/api/reservations/{id}/approve` | POST | 审批：`{"approved": true}` / `{"approved": false, "reason": "时间冲突"}` |
| `/api/reservations/{id}/check-in` | POST | 签到（已通过的预约） |
| `/api/reservations/{id}/cancel` | POST | 取消预约 |
| `/api/reservations/my` | GET | 我的预约 |
| `/api/reservations/pending` | GET | 待审批列表（老师/管理员） |
| `/api/consumables` | GET / POST | 耗材分页 / 新增耗材 |
| `/api/consumables/low-stock` | GET | 低库存列表 |
| `/api/consumables/issue` | POST | 领用耗材 |
| `/api/consumables/records/my` | GET | 我的领用记录 |
| `/api/repairs` | POST / GET | 报修 / 工单列表 |
| `/api/repairs/{id}/handle` | POST | 处理工单：`{"status": "ASSIGNED", "assigneeId": 2}` |
| `/api/credit/score` | GET | 我的信用分 |
| `/api/credit/records` | GET | 信用分变动记录 |

### curl 示例

```bash
# 1. 注册
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"username":"20230101","password":"123456","realName":"张三","role":"STUDENT","college":"计算机学院"}'

# 2. 登录，拿到 token
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"20230101","password":"123456"}'

# 3. 查设备（把 TOKEN 换成上一步返回的）
curl http://localhost:8080/api/equipment?page=1\&size=10 \
  -H 'Authorization: Bearer TOKEN'

# 4. 预约 3D 打印机（设备 id=4）
curl -X POST http://localhost:8080/api/reservations \
  -H 'Authorization: Bearer TOKEN' -H 'Content-Type: application/json' \
  -d '{"equipmentId":4,"startTime":"2027-01-05 09:00:00","endTime":"2027-01-05 11:00:00","purpose":"课程设计打印模型"}'

# 5. 领用耗材（PLA 耗材 id=1，领 2 卷）
curl -X POST http://localhost:8080/api/consumables/issue \
  -H 'Authorization: Bearer TOKEN' -H 'Content-Type: application/json' \
  -d '{"consumableId":1,"quantity":2,"purpose":"课程设计"}'

# 6. 报修
curl -X POST http://localhost:8080/api/repairs \
  -H 'Authorization: Bearer TOKEN' -H 'Content-Type: application/json' \
  -d '{"equipmentId":5,"faultDesc":"激光头不出光"}'
```

统一返回格式：

```json
{"code": 200, "message": "ok", "data": {...}}
```

## 数据库设计

9 张表，见 `src/main/resources/db/schema.sql`：

- `users`：用户 + 信用分 + 角色（逻辑删除）
- `labs`：实验室
- `equipment`：设备（`lab_id`、`status`、`type` 建了索引）
- `reservations`：预约（`uk_equipment_start(equipment_id, start_time)` 唯一索引 + `checked_in` 签到字段）
- `approvals`：审批记录（每次审批留痕）
- `consumables`：耗材（`stock`、`low_threshold`）
- `consumable_records`：领用记录
- `repair_orders`：维修工单
- `credit_records`：信用分变动记录

种子数据：4 个实验室（电子信息 / 机械制造 / 化学分析 / 3D打印创新），10 台设备（示波器、信号发生器、3D打印机、离心机、分析天平、数控铣床等），8 种耗材（PLA 耗材、离心管、手套、焊锡丝等）。种子数据里**没有预置用户**，请用 `/api/auth/register` 注册（ADMIN 不允许自助注册）。

## 面试亮点（怎么讲这个项目）

1. **防重复预约，三层讲法**：Redis 分布式锁（`SET NX EX`，随机 value 防误删）→ DB 查重叠时间段（`start < 新 end AND end > 新 start`，不是只比开始时间相等）→ 唯一索引兜底。面试官追问“两个人同时点预约怎么办”，就按这个顺序讲。
2. **防超发库存**：领用不用“先查再减”，而是条件更新 `UPDATE ... SET stock = stock - ? WHERE id = ? AND stock >= ?`，返回 0 行即库存不足回滚。
3. **状态机**：预约 PENDING → APPROVED / REJECTED → COMPLETED / NOSHOW，维修 REPORTED → ASSIGNED → REPAIRING → COMPLETED → ACCEPTED，每个流转都校验当前状态，驳回必填理由、验收后设备自动恢复可用。
4. **定时任务 + 信用分**：签到区分“正常用完”和“爽约”，爽约扣分、低分禁约，全程留痕可查。
5. **工程规范**：Controller-Service-Mapper 分层、统一返回体、全局异常处理、参数校验、逻辑删除、配置用环境变量注入。

## 诚实说明 / 局限

- 没有前端页面，只有一个 `src/main/resources/static/index.html` 简易说明页；接口用 curl / Postman / Apifox 测试。
- 没有接入短信 / 邮件通知，审批结果需要调用方主动查询。
- Redis 不可用时预约接口会报错（未做降级），生产应加降级或熔断。
- 爽约判定依赖签到：如果学生用了设备但忘了签到，会被误判爽约；真实场景应接扫码签到或设备使用记录。
- 本项目未做性能压测，简历和面试里不要写“支撑多少并发”这类没有实测数据的说法。
- 种子数据均为示例，未包含任何真实个人信息。

## 简历上怎么写（示例，需按真实情况改）

> 高校实验室设备预约系统（Spring Boot + MyBatis-Plus + MySQL + Redis）· 独立开发
> - 实现设备按时间段预约，Redis 分布式锁 + DB 查重叠 + 唯一索引三层防重复预约
> - 实现耗材领用条件更新防超发，库存不足时事务回滚
> - 实现审批流、维修工单流转、信用分与定时任务（爽约扣分、低分禁约）
