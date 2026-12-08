package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("t_group")
public class GroupDO {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String gid;
    private String name;
    private String username;
    private Integer sortOrder;
    private Date createTime;
    private Date updateTime;
    @TableLogic          // 逻辑删除：查询自动加 del_flag=0，调 delete 自动变成 UPDATE del_flag=1
    private Integer delFlag;
}
