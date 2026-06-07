package com.mes.masterdata.domain;

import com.mes.masterdata.domain.entity.RoutingEntity;
import com.mes.masterdata.domain.entity.RoutingItemEntity;
import lombok.Data;

import java.util.List;

/**
 * 工艺路线创建/更新请求(V3.5)
 * 主表 + 工序明细一次性提交
 */
@Data
public class RoutingRequestDTO {
    private RoutingEntity routing;
    private List<RoutingItemEntity> items;
}
