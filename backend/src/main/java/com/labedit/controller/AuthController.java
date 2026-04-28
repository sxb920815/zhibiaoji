package com.labedit.controller;

import com.labedit.common.Result;
import com.labedit.config.JwtUtil;
import com.labedit.dto.LoginRequest;
import com.labedit.dto.LoginResult;
import com.labedit.dto.PhoneLoginRequest;
import com.labedit.dto.SendSmsRequest;
import com.labedit.service.SmsService;
import com.labedit.service.UserService;
import io.jsonwebtoken.Claims;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final SmsService smsService;
    private final JwtUtil jwtUtil;

    public AuthController(UserService userService, SmsService smsService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.smsService = smsService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public Result<LoginResult> login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = userService.login(request.getCode());
        return Result.success(result);
    }

    @PostMapping("/send-sms")
    public Result<Void> sendSms(@Valid @RequestBody SendSmsRequest request) {
        smsService.sendCode(request.getPhone());
        return Result.success();
    }

    @PostMapping("/phone-login")
    public Result<LoginResult> phoneLogin(@Valid @RequestBody PhoneLoginRequest request) {
        LoginResult result = userService.loginByPhone(request.getPhone(), request.getCode());
        return Result.success(result);
    }

    @PostMapping("/auto-login")
    public Result<LoginResult> autoLogin(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return Result.success(null);
        }
        String token = authHeader.substring(7);
        if (!jwtUtil.validateToken(token)) {
            return Result.success(null);
        }
        try {
            Claims claims = jwtUtil.parseToken(token);
            if (!"user".equals(claims.get("type"))) {
                return Result.success(null);
            }
            Long userId = Long.valueOf(claims.getSubject());
            int sessionVersion = claims.get("sessionVersion", Integer.class);
            LoginResult result = userService.autoLogin(userId, sessionVersion);
            return Result.success(result);
        } catch (Exception e) {
            return Result.success(null);
        }
    }
}
