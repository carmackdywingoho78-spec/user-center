-- 风控第 1 步：t_link 加审核相关的 3 个字段
-- 注意：t_link 是逻辑表，MySQL 里真正存在的是 t_link_0 ~ t_link_15，16 张表都要改
-- 用法：先把 t_link_0 这一条写对，在 Navicat 里单独执行成功；再发给 Claude 生成其余 15 张


ALTER TABLE t_link_0
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
-- 填空 ①：给 t_link_0 加 3 列，都放在 enable_status 后面（AFTER enable_status，再 AFTER 前一列）
--   audit_status ：tinyint，不能为空，默认值？（想想：新建的短链默认是什么状态）注释 '审核状态 0待审 1通过 2拒绝'
--   risk_score   ：tinyint，可以为空（还没审完时没有分数），注释 '风险分 0-10'
--   risk_reason  ：varchar(512)，可以为空，注释 '风险原因'
--   语法提示：ALTER TABLE 表名
--               ADD COLUMN 列名 类型 [NOT NULL] [DEFAULT 值] COMMENT '注释' AFTER 前一列,
--               ADD COLUMN ...,
--               ADD COLUMN ...;


-- 其余 15 张分表（和 t_link_0 完全一样，只改表名）
ALTER TABLE t_link_1
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_2
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_3
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_4
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_5
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_6
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_7
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_8
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_9
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_10
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_11
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_12
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_13
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_14
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;
ALTER TABLE t_link_15
  ADD COLUMN audit_status tinyint NOT NULL DEFAULT 0 COMMENT '审核状态 0待审 1通过 2拒绝' AFTER enable_status,
  ADD COLUMN risk_score   tinyint      DEFAULT NULL COMMENT '风险分 0-10' AFTER audit_status,
  ADD COLUMN risk_reason  varchar(512) DEFAULT NULL COMMENT '风险原因'   AFTER risk_score;

-- 老数据处理：保持待审（audit_status = 0），不写 UPDATE
--   1. 我们的设计是"先能用"：跳转只看 enable_status，待审不影响老短链使用
--   2. 老数据从没审过，标成"通过"等于数据说假话；留在待审，以后存量回扫直接取 audit_status = 0 的丢进 MQ
--   另一种做法：标成通过（给老数据豁免），很多公司上线新审核时也这么做
