CREATE TABLE t_group (
  id          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  gid         varchar(32)  NOT NULL COMMENT '分组标识',
  name        varchar(64)  NOT NULL COMMENT '分组名称',
  username    varchar(256) NOT NULL COMMENT '所属用户',
  sort_order  int          NOT NULL DEFAULT 0 COMMENT '排序',
  create_time datetime     DEFAULT NULL COMMENT '创建时间',
  update_time datetime     DEFAULT NULL COMMENT '修改时间',
  del_flag    tinyint(1)   NOT NULL DEFAULT 0 COMMENT '删除标识 0：未删除 1：已删除',
  PRIMARY KEY (id),
  UNIQUE KEY idx_unique_username_gid (username, gid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分组表';