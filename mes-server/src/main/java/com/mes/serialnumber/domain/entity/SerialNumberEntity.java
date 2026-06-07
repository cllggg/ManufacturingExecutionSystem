package com.mes.serialnumber.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("serial_number")
public class SerialNumberEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String serialNo;
    private Long productId;
    private Long workOrderId;
    private Long reportId;
    private String lotNo;
    private Long lineId;
    private String status;          // produced/inspected/shipped/recalled/scrapped
    private String qualityStatus;   // good/defect/rework/pending/unknown
    private LocalDateTime producedTime;
    private LocalDateTime inspectedTime;
    private LocalDateTime shippedTime;
    private String customer;
    private String remark;
    private String tenantId;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdTime;
}
