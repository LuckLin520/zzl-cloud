package com.zzl.geo.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 统一分页视图。
 */
@Data
@Schema(description = "分页结果")
public class PageVO<T> {

    @Schema(description = "总条数")
    private long total;

    @Schema(description = "页码")
    private long pageNum;

    @Schema(description = "每页条数")
    private long pageSize;

    @Schema(description = "当前页数据")
    private List<T> records;

    public static <T> PageVO<T> of(long total, long pageNum, long pageSize, List<T> records) {
        PageVO<T> page = new PageVO<>();
        page.setTotal(total);
        page.setPageNum(pageNum);
        page.setPageSize(pageSize);
        page.setRecords(records);
        return page;
    }
}
