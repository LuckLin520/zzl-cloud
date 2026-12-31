package com.zzl.geo.platform.service;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.zzl.commonbase.enums.CodeEnum;
import com.zzl.commonbase.exception.BusinessException;
import com.zzl.geo.config.GeoProperties;
import com.zzl.geo.mapper.ApiUserMapper;
import com.zzl.geo.mapper.BalanceTxMapper;
import com.zzl.geo.model.entity.ApiUserDO;
import com.zzl.geo.model.entity.BalanceTxDO;
import com.zzl.geo.platform.model.dto.LoginDTO;
import com.zzl.geo.platform.model.dto.RegisterDTO;
import com.zzl.geo.platform.model.vo.LoginVO;
import com.zzl.geo.platform.model.vo.UserVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 平台账号：注册（邮箱验证码）/登录（邮箱或用户名，Sa-Token）/资料。密码 BCrypt 哈希存储。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final ApiUserMapper userMapper;
    private final BalanceTxMapper txMapper;
    private final GeoProperties props;
    private final EmailCodeService emailCodeService;

    /** 用户名展示列长度上限（VARCHAR(32)），预留随机后缀空间 */
    private static final int USERNAME_MAX = 32;

    @Transactional(rollbackFor = Exception.class)
    public LoginVO register(RegisterDTO dto) {
        // 先核销验证码（一次性，防复用），再查邮箱占用
        emailCodeService.verify(dto.getEmail().trim().toLowerCase(), dto.getEmailCode());
        String email = dto.getEmail().trim().toLowerCase();
        if (userMapper.selectCount(Wrappers.<ApiUserDO>lambdaQuery().eq(ApiUserDO::getEmail, email)) > 0) {
            throw new BusinessException(CodeEnum.AUTH_ACCOUNT_EXIST);
        }
        ApiUserDO user = new ApiUserDO();
        user.setUsername(deriveUsername(email));
        user.setEmail(email);
        user.setPassword(BCrypt.hashpw(dto.getPassword(), BCrypt.gensalt()));
        user.setNickname(user.getUsername());
        user.setRole("USER");
        user.setBalance(BigDecimal.ZERO);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);

        BigDecimal gift = props.getPortal().getRegisterGift();
        if (gift.signum() > 0) {
            userMapper.addBalance(user.getId(), gift);
            saveTx(user.getId(), "GIFT", gift, gift, "注册赠送", null);
        }
        log.info("[platform] 新用户注册：{}（{}，赠送 {} 元）", user.getUsername(), email, gift);
        return issueSession(user.getId());
    }

    /** 用户名 = 邮箱前缀（非法字符转 _），被占用时追加随机后缀重试 */
    private String deriveUsername(String email) {
        String prefix = email.substring(0, email.indexOf('@')).replaceAll("[^a-zA-Z0-9_]", "_");
        String base = prefix.length() > USERNAME_MAX - 5 ? prefix.substring(0, USERNAME_MAX - 5) : prefix;
        String candidate = base;
        for (int i = 0; i < 5 && userMapper.selectCount(Wrappers.<ApiUserDO>lambdaQuery().eq(ApiUserDO::getUsername, candidate)) > 0; i++) {
            candidate = base + "_" + RandomUtil.randomString(4);
        }
        return candidate;
    }

    public LoginVO login(LoginDTO dto) {
        String account = dto.getAccount().trim();
        // 邮箱优先，兼容老用户名；未注册/密码错误统一提示，避免账号枚举
        ApiUserDO user = userMapper.selectOne(Wrappers.<ApiUserDO>lambdaQuery().eq(ApiUserDO::getEmail, account));
        if (user == null) {
            user = userMapper.selectOne(Wrappers.<ApiUserDO>lambdaQuery().eq(ApiUserDO::getUsername, account));
        }
        if (user == null || !BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        return issueSession(user.getId());
    }

    public UserVO me() {
        return toVO(requireUser(StpUtil.getLoginIdAsLong()));
    }

    public void changePassword(Long userId, String oldPassword, String newPassword) {
        ApiUserDO user = requireUser(userId);
        if (!BCrypt.checkpw(oldPassword, user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        ApiUserDO update = new ApiUserDO();
        update.setId(userId);
        update.setPassword(BCrypt.hashpw(newPassword, BCrypt.gensalt()));
        update.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(update);
    }

    /** 事务内发会话无副作用，注册后直接走同一入口 */
    private LoginVO issueSession(Long userId) {
        StpUtil.login(userId);
        return new LoginVO(StpUtil.getTokenValue(), toVO(requireUser(userId)));
    }

    public ApiUserDO requireUser(Long userId) {
        ApiUserDO user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(CodeEnum.AUTH_ACCOUNT_NOT_FOUND);
        }
        return user;
    }

    public void saveTx(Long userId, String type, BigDecimal amount, BigDecimal balanceAfter, String remark, Long operatorId) {
        BalanceTxDO tx = new BalanceTxDO();
        tx.setUserId(userId);
        tx.setType(type);
        tx.setAmount(amount);
        tx.setBalanceAfter(balanceAfter);
        tx.setRemark(remark);
        tx.setOperatorId(operatorId);
        tx.setCreateTime(LocalDateTime.now());
        txMapper.insert(tx);
    }

    public UserVO toVO(ApiUserDO user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setRole(user.getRole());
        vo.setBalance(user.getBalance());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
