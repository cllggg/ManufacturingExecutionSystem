package com.mes.common.response;

import lombok.Data;

import java.util.List;

@Data
public class PageResult<T> {

    private List<T> records;
    private long total;
    private int pageNo;
    private int pageSize;
    private int pages;

    public static <T> PageResult<T> of(List<T> records, long total, int pageNo, int pageSize) {
        PageResult<T> result = new PageResult<>();
        result.records = records;
        result.total = total;
        result.pageNo = pageNo;
        result.pageSize = pageSize;
        result.pages = (int) Math.ceil((double) total / pageSize);
        return result;
    }
}