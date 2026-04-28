package com.labedit.service;

import com.labedit.common.exception.BusinessException;
import com.labedit.config.JwtUtil;
import com.labedit.dto.LoginResult;
import com.labedit.entity.User;
import com.labedit.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final int AUTO_LOGIN_DAYS = 3;

    private final UserRepository userRepository;
    private final SmsService smsService;
    private final JwtUtil jwtUtil;

    public UserService(UserRepository userRepository, SmsService smsService, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.smsService = smsService;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 微信小程序登录。
     * 实际项目中应调用微信code2session接口换取openId。
     * 这里简化处理：直接用code模拟openId。
     */
    public LoginResult login(String code) {
        // 模拟：实际应调用 https://api.weixin.qq.com/sns/jscode2session
        String openId = "mock_openid_" + code;

        Optional<User> existing = userRepository.findByOpenId(openId);
        User user;
        if (existing.isPresent()) {
            user = existing.get();
        } else {
            user = new User();
            user.setOpenId(openId);
            user.setNickname("用户" + code.substring(Math.max(0, code.length() - 8)));
        }

        user.setLastActiveTime(LocalDateTime.now());
        user.setSessionVersion(user.getSessionVersion() + 1);
        user = userRepository.save(user);

        String token = jwtUtil.generateUserToken(user.getId(), user.getOpenId(), user.getSessionVersion());
        return new LoginResult(token, user);
    }

    /**
     * 手机验证码登录。验证码由 SmsService 校验（万能码 123456 仍可用）。
     */
    public LoginResult loginByPhone(String phone, String code) {
        if (!smsService.verifyCode(phone, code)) {
            throw new BusinessException("验证码错误或已过期");
        }

        try {
            Optional<User> existing = userRepository.findByPhone(phone);
            User user;
            if (existing.isPresent()) {
                user = existing.get();
            } else {
                user = new User();
                user.setPhone(phone);
                user.setOpenId("phone_" + phone);
                user.setNickname("用户" + phone.substring(Math.max(0, phone.length() - 4)));
            }

            user.setLastActiveTime(LocalDateTime.now());
            user.setSessionVersion(user.getSessionVersion() + 1);
            user = userRepository.save(user);

            String token = jwtUtil.generateUserToken(user.getId(), user.getOpenId(), user.getSessionVersion());
            return new LoginResult(token, user);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("手机号登录失败 phone={}", phone, e);
            throw new BusinessException("登录失败，请稍后重试");
        }
    }

    /**
     * 自动登录检查：
     * 1. 检查 sessionVersion 是否匹配（防止多设备登录）
     * 2. 检查 lastActiveTime 是否在3天内
     * 返回 null 表示不满足自动登录条件，调用方应静默失败
     */
    public LoginResult autoLogin(Long userId, int sessionVersion) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return null;

        if (user.getSessionVersion() != sessionVersion) return null;

        if (user.getLastActiveTime() == null ||
                user.getLastActiveTime().plusDays(AUTO_LOGIN_DAYS).isBefore(LocalDateTime.now())) {
            return null;
        }

        user.setLastActiveTime(LocalDateTime.now());
        user = userRepository.save(user);

        String token = jwtUtil.generateUserToken(user.getId(), user.getOpenId(), user.getSessionVersion());
        return new LoginResult(token, user);
    }

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("用户不存在"));
    }

    public void updateLastActive(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            user.setLastActiveTime(LocalDateTime.now());
            userRepository.save(user);
        });
    }
}
