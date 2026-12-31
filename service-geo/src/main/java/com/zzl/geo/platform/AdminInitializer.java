package com.zzl.geo.platform;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zzl.geo.config.GeoProperties;
import com.zzl.geo.mapper.ApiUserMapper;
import com.zzl.geo.model.entity.ApiUserDO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理员引导：系统中不存在 ADMIN 时创建 admin 账号（密码取 geo.portal.admin-init-password）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final ApiUserMapper userMapper;
    private final GeoProperties props;

    @Override
    public void run(ApplicationArguments args) {
        Long count = userMapper.selectCount(Wrappers.<ApiUserDO>lambdaQuery().eq(ApiUserDO::getRole, "ADMIN"));
        if (count > 0) {
            return;
        }
        String initPassword = props.getPortal().getAdminInitPassword();
        if (initPassword == null || initPassword.isBlank()) {
            log.warn("[platform] 未配置 geo.portal.admin-init-password，跳过管理员引导创建");
            return;
        }
        ApiUserDO admin = new ApiUserDO();
        admin.setUsername("admin");
        admin.setPassword(BCrypt.hashpw(initPassword, BCrypt.gensalt()));
        admin.setNickname("管理员");
        admin.setRole("ADMIN");
        admin.setBalance(BigDecimal.ZERO);
        admin.setStatus(1);
        admin.setCreateTime(LocalDateTime.now());
        userMapper.insert(admin);
        log.warn("[platform] 已创建初始管理员 admin（密码来自 geo.portal.admin-init-password），请登录后尽快修改");
    }
}
