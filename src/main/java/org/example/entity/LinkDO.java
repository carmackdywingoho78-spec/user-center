package org.example.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.util.Date;

@Data
@TableName("t_link")          // 写逻辑表名，不写 t_link_5，ShardingSphere 会换
public class LinkDO {
    @TableId(type = IdType.ASSIGN_ID)   // 雪花算法生成 id
    private Long id;
    private String domain;
    private String shortUri;
    private String fullShortUrl;
    private String originUrl;
    private Integer clickNum;
    private String gid;
    private Integer enableStatus;
    private Integer createdType;
    private Integer validDateType;
    private Date validDate;
    @TableField("`describe`")           // describe 是 MySQL 关键字，要加反引号
    private String describe;
    private Date createTime;
    private Date updateTime;
    private Long delTime;
    @TableLogic
    private Integer delFlag;
}
