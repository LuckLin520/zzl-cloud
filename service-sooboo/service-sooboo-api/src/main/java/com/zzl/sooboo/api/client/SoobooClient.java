package com.zzl.sooboo.api.client;

import com.zzl.commonbase.utils.R;
import com.zzl.sooboo.api.dto.HelloRequestDTO;
import com.zzl.sooboo.api.vo.HelloResponseVO;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/**
 * service-sooboo 对外暴露的 Spring HTTP Interface 契约。
 */
@HttpExchange
public interface SoobooClient {

    @PostExchange("/hello")
    R<HelloResponseVO> hello(@RequestBody HelloRequestDTO request);

}
