package com.mes.system.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_permission")
public class SysPermissionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String permCode;
    private String permName;
    private Long parentId;
    private String type;            // menu / button
    private String path;
    private String component;
    private String icon;
    private Integer sortOrder;
    private String status;
    private LocalDateTime createdTime;
}
