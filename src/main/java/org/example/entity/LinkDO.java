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
    // 填空 ③：加 3 个字段，和表里的 audit_status / risk_score / risk_reason 对应
    //   提示：MyBatis-Plus 默认把驼峰 auditStatus 映射成下划线 audit_status，不用加注解
    //   tinyint 在 Java 里用什么类型？看看上面 enableStatus 是怎么写的
    private Integer auditStatus;
    private Integer riskScore;
    private String riskReason;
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
