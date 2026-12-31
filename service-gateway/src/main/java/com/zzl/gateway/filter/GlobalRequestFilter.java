package com.zzl.gateway.filter;

import com.zzl.commonbase.utils.PathUtils;
import com.zzl.gateway.config.CryptoConfig;
import com.zzl.gateway.utils.CryptoUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * 请求过滤器
 *
 * @author Lucklin
 * @date 2023/08/16
 */
@Slf4j
@Component
@Order(-9)
public class GlobalRequestFilter implements GlobalFilter {

    public static final String AES_KEY = "AES_KEY";

    @Resource
    private CryptoConfig cryptoConfig;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if (cryptoConfig.isEnabled() && checkNeedDecryption(request)) {
            return rebuildBody(exchange, chain);
        }
        return chain.filter(exchange);
    }

    /**
     * 检查是否需要解密。
     *
     * @param request 请求
     * @return boolean
     */
    private boolean checkNeedDecryption(ServerHttpRequest request) {
        String path = request.getURI().getPath();
        return !HttpMethod.GET.equals(request.getMethod())
                && !PathUtils.isExcludePath(cryptoConfig.getCryptoWhitelist(), path, false);
    }

    /**
     * 请求体解密
     *
     * @param exchange 交换
     * @param chain    链
     * @return {@link Mono}<{@link Void}>
     */
    private Mono<Void> rebuildBody(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        return DataBufferUtils.join(request.getBody()).flatMap(dataBuffer -> {
            byte[] raw;
            try {
                raw = new byte[dataBuffer.readableByteCount()];
                dataBuffer.read(raw);
            } finally {
                DataBufferUtils.release(dataBuffer);
            }
            String cipherText = new String(raw, StandardCharsets.UTF_8);
            SecretKey secretKey = CryptoUtils.getSecretKey(cipherText);
            exchange.getAttributes().put(AES_KEY, secretKey);

            String decryptedRequestBody = CryptoUtils.decrypt(cipherText, secretKey);
            byte[] plain = decryptedRequestBody.getBytes(StandardCharsets.UTF_8);
            ServerHttpRequestDecorator decorator = getDecorator(exchange, plain, request);
            return chain.filter(exchange.mutate().request(decorator).build());
        })
        // body 为空时 join 返回 Mono.empty()，不兜底的话整条链在这里断掉，表现为请求一直挂住
        .switchIfEmpty(Mono.defer(() -> chain.filter(exchange)));
    }

    private static ServerHttpRequestDecorator getDecorator(ServerWebExchange exchange, byte[] plain, ServerHttpRequest request) {
        return new ServerHttpRequestDecorator(request) {
            @Override public HttpHeaders getHeaders() {
                HttpHeaders httpHeaders = new HttpHeaders();
                httpHeaders.putAll(super.getHeaders());
                httpHeaders.remove(HttpHeaders.CONTENT_LENGTH);
                httpHeaders.set(HttpHeaders.TRANSFER_ENCODING, "chunked");
                return httpHeaders;
            }
            @Override public Flux<DataBuffer> getBody() {
                return Flux.just(exchange.getResponse().bufferFactory().wrap(plain));
            }
        };
    }
}
