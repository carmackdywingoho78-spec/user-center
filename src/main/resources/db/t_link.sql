-- 短链接相关表：t_link 按 gid 分 16 张表，t_link_goto 按 full_short_url 分 16 张表
-- 用法：在 user_center 库里整段执行
-- short_uri 用 utf8mb4_bin：区分大小写，aB3 和 ab3 是两个不同的短链
-- 唯一索引带 del_time：逻辑删除后，同名短链还能再生成

-- ① 短链接主表（分片键：gid）——“我的分组下有哪些短链”都在这里查
CREATE TABLE IF NOT EXISTS t_link_0 (
  id              bigint        NOT NULL AUTO_INCREMENT COMMENT '主键',
  domain          varchar(128)  DEFAULT NULL COMMENT '域名，如 nurl.ink',
  short_uri       varchar(8)    CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '短链码，如 3cZf2a',
  full_short_url  varchar(128)  CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '完整短链接 = domain/short_uri',
  origin_url      varchar(1024) NOT NULL COMMENT '原始长链接',
  click_num       int           NOT NULL DEFAULT 0 COMMENT '点击量',
  gid             varchar(32)   NOT NULL COMMENT '分组标识（分片键）',
  enable_status   tinyint(1)    NOT NULL DEFAULT 0 COMMENT '启用标识 0：启用 1：未启用',
  created_type    tinyint(1)    NOT NULL DEFAULT 0 COMMENT '创建类型 0：接口 1：控制台',
  valid_date_type tinyint(1)    NOT NULL DEFAULT 0 COMMENT '有效期类型 0：永久 1：自定义',
  valid_date      datetime      DEFAULT NULL COMMENT '有效期',
  `describe`      varchar(1024) DEFAULT NULL COMMENT '描述',
  create_time     datetime      DEFAULT NULL COMMENT '创建时间',
  update_time     datetime      DEFAULT NULL COMMENT '修改时间',
  del_time        bigint        NOT NULL DEFAULT 0 COMMENT '删除时间戳，未删除为 0',
  del_flag        tinyint(1)    NOT NULL DEFAULT 0 COMMENT '删除标识 0：未删除 1：已删除',
  PRIMARY KEY (id),
  UNIQUE KEY idx_unique_full_short_url (full_short_url, del_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短链接表';

CREATE TABLE IF NOT EXISTS t_link_1 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_2 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_3 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_4 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_5 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_6 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_7 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_8 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_9 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_10 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_11 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_12 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_13 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_14 LIKE t_link_0;
CREATE TABLE IF NOT EXISTS t_link_15 LIKE t_link_0;

-- ② 路由表（分片键：full_short_url）——用户点短链跳转时，只知道短链，靠它找到 gid
CREATE TABLE IF NOT EXISTS t_link_goto_0 (
  id             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  gid            varchar(32)  NOT NULL COMMENT '分组标识',
  full_short_url varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '完整短链接（分片键）',
  PRIMARY KEY (id),
  UNIQUE KEY idx_unique_full_short_url (full_short_url)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='短链接路由表';

CREATE TABLE IF NOT EXISTS t_link_goto_1 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_2 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_3 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_4 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_5 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_6 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_7 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_8 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_9 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_10 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_11 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_12 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_13 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_14 LIKE t_link_goto_0;
CREATE TABLE IF NOT EXISTS t_link_goto_15 LIKE t_link_goto_0;