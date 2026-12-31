package com.zzl.geo.platform.controller;

import com.zzl.commonbase.utils.R;
import com.zzl.geo.model.entity.ApiProductDO;
import com.zzl.geo.platform.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 门户公开数据：API 定价（无需登录）。
 */
@Tag(name = "门户公开")
@RestController
@RequestMapping("/portal")
@RequiredArgsConstructor
public class PortalProductController {

    private final ProductService productService;

    @PostMapping("/products")
    @Operation(summary = "上架中的计费商品（官网定价页）")
    public R<List<ApiProductDO>> products() {
        return R.ok(productService.listEnabled());
    }
}
