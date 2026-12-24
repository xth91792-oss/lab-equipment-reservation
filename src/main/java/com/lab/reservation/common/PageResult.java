package com.lab.reservation.common;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** 分页返回体 */
@Data
@AllArgsConstructor
public class PageResult<T> {
    private long total;
    private long page;
    private long size;
    private List<T> records;
}
