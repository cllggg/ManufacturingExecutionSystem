package com.mes.masterdata.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("routing_item")
public class RoutingItemEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long routingId;
    private Long operationId;
    private Integer seqNo;
    private BigDecimal standardTime;
    private String description;
}