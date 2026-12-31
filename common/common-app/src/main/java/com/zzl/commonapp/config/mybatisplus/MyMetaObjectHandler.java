package com.zzl.commonapp.config.mybatisplus;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingClass;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * @remark mybatisplus 入库拦截
 */
@Component
@ConditionalOnMissingClass({"com.zzl.gateway.GatewayApplication"})
public class MyMetaObjectHandler implements MetaObjectHandler {
    @Value("${spring.application.name}")
    private String applicationName;

    @Override
    public void insertFill(MetaObject metaObject) {
        this.setFieldValByName("createTime", LocalDateTime.now(), metaObject);
        this.setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
        // 设置创建人、编辑人信息
//        Long userId = StpUtil.getLoginIdAsLong();
//        if (ObjectUtil.isNotEmpty(userId)) {
//            this.setFieldValByName("creatorId", userId, metaObject);
//            this.setFieldValByName("updaterId", userId, metaObject);
//        }
        //        DefaultCacheUser user = getCacheUser();
//        if (ObjectUtil.isNotEmpty(user)) {
//            this.setFieldValByName("creator", user.getUsername(), metaObject);
//            this.setFieldValByName("updater", user.getUsername(), metaObject);
//        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.setFieldValByName("updateTime", LocalDateTime.now(), metaObject);
//        // 设置编辑人信息
//        DefaultCacheUser user = getCacheUser();
//        if (ObjectUtil.isNotEmpty(user)) {
//            this.setFieldValByName("updaterId", user.getId(), metaObject);
//            this.setFieldValByName("updater", user.getUsername(), metaObject);
//        }
    }

//    private DefaultCacheUser getCacheUser() {
//        String feignHeader = RequestHeaderUtils.get(CommonConst.FEIGN_HEADER_KEY);
//        if (feignHeader != null) {
//            if (CommonConst.SERVICE_CZXT.equals(feignHeader)){
//                return CacheUser.get();
//            }
//            return AdminCacheUser.get();
//        }else {
//            if (CommonConst.SERVICE_CZXT.equals(applicationName)){
//                return CacheUser.get();
//            }
//            return AdminCacheUser.get();
//        }
//    }
}

