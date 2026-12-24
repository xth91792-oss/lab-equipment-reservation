-- ============================================================
-- 高校实验室设备预约 + 耗材领用系统
-- MySQL 8，字符集 utf8mb4，执行：mysql -uroot -p < schema.sql
-- 或 docker-compose 首次启动自动执行
-- 种子账号密码均为 123456（BCrypt 密文，生产环境请改掉）
-- ============================================================
CREATE DATABASE IF NOT EXISTS lab_reservation
  DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_unicode_ci;
USE lab_reservation;

-- ---------------- 1. 用户 ----------------
CREATE TABLE IF NOT EXISTS users (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
  username    VARCHAR(50)  NOT NULL UNIQUE COMMENT '登录账号（学号/工号）',
  password    VARCHAR(255) NOT NULL COMMENT 'BCrypt 密文',
  real_name   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
  role        VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT 'STUDENT 学生 / TEACHER 老师 / ADMIN 管理员',
  phone       VARCHAR(20)  NULL COMMENT '手机号',
  college     VARCHAR(100) NULL COMMENT '学院',
  credit_score INT         NOT NULL DEFAULT 100 COMMENT '信用分，初始 100，低于 60 禁止新建预约',
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 0 停用',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除 1 已删'
) ENGINE=InnoDB COMMENT='用户';

-- ---------------- 2. 实验室 ----------------
CREATE TABLE IF NOT EXISTS labs (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  name        VARCHAR(100) NOT NULL COMMENT '实验室名称',
  building    VARCHAR(100) NULL COMMENT '楼宇 / 房间号',
  manager_id  BIGINT NULL COMMENT '负责人（老师）用户 id',
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0
) ENGINE=InnoDB COMMENT='实验室';

-- ---------------- 3. 设备 ----------------
CREATE TABLE IF NOT EXISTS equipment (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  lab_id      BIGINT NOT NULL COMMENT '所属实验室',
  name        VARCHAR(100) NOT NULL COMMENT '设备名称',
  type        VARCHAR(50)  NULL COMMENT '设备类型：示波器 / 3D打印机 / 离心机 等',
  model       VARCHAR(100) NULL COMMENT '型号',
  status      VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE' COMMENT 'AVAILABLE 可用 / IN_USE 使用中 / MAINTENANCE 维修中 / SCRAPPED 报废',
  description VARCHAR(500) NULL,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  INDEX idx_equipment_lab (lab_id),
  INDEX idx_equipment_status (status),
  INDEX idx_equipment_type (type)
) ENGINE=InnoDB COMMENT='设备';

-- ---------------- 4. 预约 ----------------
-- 防重复预约靠三层：① 唯一索引（同一设备 + 同一开始时间）
-- ② Service 层查重叠时间段 ③ Redis 分布式锁（见 ReservationServiceImpl）
CREATE TABLE IF NOT EXISTS reservations (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT NOT NULL COMMENT '预约人',
  equipment_id BIGINT NOT NULL COMMENT '设备 id',
  start_time  DATETIME NOT NULL COMMENT '开始时间',
  end_time    DATETIME NOT NULL COMMENT '结束时间',
  purpose     VARCHAR(500) NULL COMMENT '用途说明',
  status      VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待审批 / APPROVED 已通过 / REJECTED 已驳回 / CANCELLED 已取消 / COMPLETED 已完成 / NOSHOW 爽约',
  checked_in  TINYINT NOT NULL DEFAULT 0 COMMENT '0 未签到 1 已签到',
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted     TINYINT NOT NULL DEFAULT 0,
  INDEX idx_res_equipment_time (equipment_id, start_time, end_time),
  INDEX idx_res_user (user_id),
  UNIQUE KEY uk_equipment_start (equipment_id, start_time)
) ENGINE=InnoDB COMMENT='设备预约';

-- ---------------- 5. 审批记录 ----------------
CREATE TABLE IF NOT EXISTS approvals (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  reservation_id BIGINT NOT NULL COMMENT '预约 id',
  approver_id    BIGINT NOT NULL COMMENT '审批人（老师）',
  result         VARCHAR(20) NOT NULL COMMENT 'APPROVED 通过 / REJECTED 驳回',
  reason         VARCHAR(500) NULL COMMENT '驳回理由 / 备注',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_approval_reservation (reservation_id)
) ENGINE=InnoDB COMMENT='预约审批记录';

-- ---------------- 6. 耗材 ----------------
CREATE TABLE IF NOT EXISTS consumables (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL COMMENT '耗材名称',
  unit          VARCHAR(20)  NOT NULL DEFAULT '个' COMMENT '单位：个 / 盒 / 瓶 / 包',
  stock         INT NOT NULL DEFAULT 0 COMMENT '当前库存（>= 0，Service 层用条件更新防超发）',
  low_threshold INT NOT NULL DEFAULT 10 COMMENT '低库存预警阈值',
  lab_id        BIGINT NULL COMMENT '所属实验室（可空表示公共耗材）',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted       TINYINT NOT NULL DEFAULT 0,
  INDEX idx_consumable_lab (lab_id)
) ENGINE=InnoDB COMMENT='耗材';

-- ---------------- 7. 耗材领用记录 ----------------
CREATE TABLE IF NOT EXISTS consumable_records (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  consumable_id  BIGINT NOT NULL,
  user_id        BIGINT NOT NULL COMMENT '领用人',
  quantity       INT NOT NULL COMMENT '领用数量 > 0',
  purpose        VARCHAR(500) NULL,
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_record_consumable (consumable_id),
  INDEX idx_record_user (user_id)
) ENGINE=InnoDB COMMENT='耗材领用记录';

-- ---------------- 8. 维修工单 ----------------
CREATE TABLE IF NOT EXISTS repair_orders (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  equipment_id BIGINT NOT NULL,
  reporter_id  BIGINT NOT NULL COMMENT '报修人',
  assignee_id  BIGINT NULL COMMENT '维修负责人（管理员/老师）',
  fault_desc   VARCHAR(1000) NOT NULL COMMENT '故障描述',
  status       VARCHAR(20) NOT NULL DEFAULT 'REPORTED' COMMENT 'REPORTED 已报修 / ASSIGNED 已指派 / REPAIRING 维修中 / COMPLETED 已修好 / ACCEPTED 已验收',
  result_desc  VARCHAR(1000) NULL COMMENT '维修结果说明',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  deleted      TINYINT NOT NULL DEFAULT 0,
  INDEX idx_repair_equipment (equipment_id),
  INDEX idx_repair_status (status)
) ENGINE=InnoDB COMMENT='维修工单';

-- ---------------- 9. 信用分变动记录 ----------------
CREATE TABLE IF NOT EXISTS credit_records (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT NOT NULL,
  change_value INT NOT NULL COMMENT '变动值：负数为扣分，正数为加分',
  reason       VARCHAR(500) NULL COMMENT '变动原因，如：预约爽约 / 信用恢复',
  related_id   BIGINT NULL COMMENT '关联预约 id（可空）',
  created_at   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_credit_user (user_id)
) ENGINE=InnoDB COMMENT='信用分变动记录';

-- ============================================================
-- 种子数据（密码均为 123456 的 BCrypt 密文）
-- BCrypt("$2a$10$N.zmdr9d7uOCQb376iJqjO5ZvG0b1eQ1qYF1y1Y1y1Y1y1Y1y1Y1")
-- 注意：下面是示例密文，首次运行前请用程序生成真实密文替换，
-- 或直接用 /api/auth/register 注册新账号（推荐）。
-- ============================================================
INSERT INTO labs (id, name, building, manager_id) VALUES
  (1, '电子信息实验室', '信息楼 302', 2),
  (2, '机械制造实验室', '工程楼 105', 2),
  (3, '化学分析实验室', '化工楼 201', 2),
  (4, '3D打印创新实验室', '创新中心 101', 2)
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO equipment (id, lab_id, name, type, model, status, description) VALUES
  (1, 1, '数字示波器', '示波器', 'DSO-X 3024T', 'AVAILABLE', '4 通道 200MHz 数字示波器'),
  (2, 1, '信号发生器', '信号发生器', 'DG4062', 'AVAILABLE', '双通道函数/任意波形发生器'),
  (3, 1, '直流稳压电源', '电源', 'DP832', 'AVAILABLE', '三路输出直流稳压电源'),
  (4, 4, '3D打印机', '3D打印机', 'Bambu P1S', 'AVAILABLE', 'FDM 3D 打印机，支持 PLA/PETG'),
  (5, 4, '激光雕刻机', '激光雕刻机', 'xTool D1 Pro', 'MAINTENANCE', '20W 激光雕刻机，维修中'),
  (6, 3, '高速离心机', '离心机', 'TGL-16M', 'AVAILABLE', '台式高速冷冻离心机'),
  (7, 3, '分析天平', '分析天平', 'ME204E', 'AVAILABLE', '万分之一电子分析天平'),
  (8, 2, '数控铣床', '数控机床', 'XK7132', 'AVAILABLE', '小型数控铣床，需老师在场操作'),
  (9, 2, '万用表', '万用表', 'UT61E+', 'AVAILABLE', '数字万用表'),
  (10, 1, '逻辑分析仪', '逻辑分析仪', 'LA2532', 'AVAILABLE', '32 通道逻辑分析仪')
ON DUPLICATE KEY UPDATE name = VALUES(name);

INSERT INTO consumables (id, name, unit, stock, low_threshold, lab_id) VALUES
  (1, 'PLA 打印耗材（白色）', '卷', 25, 5, 4),
  (2, 'PLA 打印耗材（黑色）', '卷', 8, 5, 4),
  (3, '离心管 15mL', '盒', 40, 10, 3),
  (4, '一次性手套（丁腈）', '盒', 12, 10, 3),
  (5, '焊锡丝 0.8mm', '卷', 30, 5, 1),
  (6, '杜邦线（公对母）', '包', 50, 10, 1),
  (7, 'A4 打印纸', '包', 6, 10, 4),
  (8, '酒精棉片', '包', 100, 20, 3)
ON DUPLICATE KEY UPDATE name = VALUES(name);
