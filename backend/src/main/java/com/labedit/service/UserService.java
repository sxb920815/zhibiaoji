package com.labedit.service;

import com.labedit.common.exception.BusinessException;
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

    private final UserRepository userRepository;
    private final SmsService smsService;

    public UserService(UserRepository userRepository, SmsService smsService) {
        this.userRepository = userRepository;
        this.smsService = smsService;
    }

    /**
     * 微信小程序登录。
     * 实际项目中应调用微信code2session接口换取openId。
     * 这里简化处理：直接用code模拟openId。
     */
    public User login(String code) {
        // 模拟：实际应调用 https://api.weixin.qq.com/sns/jscode2session
        String openId = "mock_openid_" + code;

        Optional<User> existing = userRepository.findByOpenId(openId);
        if (existing.isPresent()) {
            User user = existing.get();
            user.setLastActiveTime(LocalDateTime.now());
            return userRepository.save(user);
        }

        User user = new User();
        user.setOpenId(openId);
        user.setNickname("用户" + code.substring(Math.max(0, code.length() - 8)));
        user.setLastActiveTime(LocalDateTime.now());
        return userRepository.save(user);
    }

    /**
     * 手机验证码登录。验证码由 SmsService 校验（万能码 123456 仍可用）。
     */
    public User loginByPhone(String phone, String code) {
        if (!smsService.verifyCode(phone, code)) {
            throw new BusinessException("验证码错误或已过期");
        }

        try {
            Optional<User> existing = userRepository.findByPhone(phone);
            if (existing.isPresent()) {
                User user = existing.get();
                user.setLastActiveTime(LocalDateTime.now());
                return userRepository.save(user);
            }

            User user = new User();
            user.setPhone(phone);
            user.setOpenId("phone_" + phone);
            user.setNickname("用户" + phone.substring(Math.max(0, phone.length() - 4)));
            user.setLastActiveTime(LocalDateTime.now());
            return userRepository.save(user);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("手机号登录失败 phone={}", phone, e);
            throw new BusinessException("登录失败，请稍后重试");
        }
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
