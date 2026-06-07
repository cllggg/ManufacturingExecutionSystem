package com.mes.serialnumber.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

public class SerialNumberDTOs {
    @Data
    public static class CreateRequest {
        @NotBlank(message = "序列号不能为空")
        private String serialNo;
        @NotNull(message = "产品不能为空")
        private Long productId;
        private Long workOrderId;
        private Long reportId;
        private String lotNo;
        private Long lineId;
        private String qualityStatus; // good/defect/rework/pending
        private String customer;
        private String remark;
    }

    @Data
    public static class BatchCreateRequest {
        @NotNull(message = "产品不能为空")
        private Long productId;
        private Long workOrderId;
        private Long reportId;
        private String lotNo;
        private Long lineId;
        private String qualityStatus;
        @NotNull
        private List<String> serialNos;
    }

    @Data
    public static class QueryRequest {
        private String keyword;      // serialNo 模糊
        private Long productId;
        private Long workOrderId;
        private String lotNo;
        private String status;
        private String qualityStatus;
        private Integer pageNum = 1;
        private Integer pageSize = 20;
    }
}
