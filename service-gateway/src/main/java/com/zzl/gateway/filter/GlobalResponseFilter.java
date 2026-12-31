package com.zzl.gateway.filter;

import com.zzl.commonbase.utils.PathUtils;
import com.zzl.gateway.config.CryptoConfig;
import com.zzl.gateway.utils.CryptoUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

/**
 * 响应过滤器
 *
 * @author Lucklin
 * @date 2023/08/16
 */
@Slf4j
@Component
@Order(-8)
public class GlobalResponseFilter implements GlobalFilter {
    @Resource
    private CryptoConfig cryptoConfig;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!cryptoConfig.isEnabled() || !checkNeedEncryption(exchange.getRequest())) {
            return chain.filter(exchange);
        }
        return rebuildBody(exchange, chain);
    }

    /**
     * 检查是否需要加密。
     *
     * @return boolean
     */
    private boolean checkNeedEncryption(ServerHttpRequest request) {
        String requestPath = request.getURI().getPath();
        boolean isSwagger = requestPath.contains("/v3/api-docs");
        boolean isExcludePath = PathUtils.isExcludePath(cryptoConfig.getCryptoWhitelist(), requestPath, false);
        return !isSwagger && !isExcludePath;
    }

    /**
     * 响应体加密
     *
     * @param exchange  交换
     * @param chain     链
     * @return {@link Mono}<{@link Void}>
     */
    private Mono<Void> rebuildBody(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpResponse response = exchange.getResponse();
        DataBufferFactory dataBufferFactory = response.bufferFactory();
        SecretKey secretKey = exchange.getAttribute(GlobalRequestFilter.AES_KEY);
        ServerHttpResponseDecorator responseDecorator = new ServerHttpResponseDecorator(response) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                if (body instanceof Flux) {
                    Flux<? extends DataBuffer> fluxBody = (Flux<? extends DataBuffer>) body;
                    return super.writeWith(fluxBody.buffer().map(dataBuffers -> {
                        DataBuffer join = dataBufferFactory.join(dataBuffers);
                        byte[] byteArray = new byte[join.readableByteCount()];
                        join.read(byteArray);
                        DataBufferUtils.release(join);
                        String responseBody = new String(byteArray, StandardCharsets.UTF_8);
//                        System.out.println("加密前 ResponseBody："+responseBody);
                        String encrypted = CryptoUtils.encrypt(responseBody, secretKey);
//                        System.out.println("加密后 ResponseBody："+encrypted);
                        byte[] encryptedByteArray = encrypted.getBytes(StandardCharsets.UTF_8);
                        response.getHeaders().setContentLength(encryptedByteArray.length);
                        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                        DataBuffer wrap = dataBufferFactory.wrap(encryptedByteArray);
                        return wrap;
                    }));
                }
                return super.writeWith(body);
            }

            @Override
            public Mono<Void> writeAndFlushWith(Publisher<? extends Publisher<? extends DataBuffer>> body) {
                return writeWith(Flux.from(body).flatMapSequential(p -> p));
            }
        };

        return chain.filter(exchange.mutate().response(responseDecorator).build());
    }
}

