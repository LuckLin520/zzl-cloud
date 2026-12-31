package com.zzl.sooboo.controller;

import com.zzl.commonbase.utils.R;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Sooboo 服务对外提供的接口
 */
@RestController
public class HelloController {

    @PostMapping("/hello")
    public R<?> hello(@RequestBody Map<String, Object> map) {

        return R.ok(map);
    }

}
