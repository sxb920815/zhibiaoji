package com.labedit.controller;

import com.labedit.common.Result;
import com.labedit.dto.LoginRequest;
import com.labedit.dto.PhoneLoginRequest;
import com.labedit.dto.SendSmsRequest;
import com.labedit.entity.User;
import com.labedit.service.SmsService;
import com.labedit.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final SmsService smsService;

    public AuthController(UserService userService, SmsService smsService) {
        this.userService = userService;
        this.smsService = smsService;
    }

    @PostMapping("/login")
    public Result<User> login(@Valid @RequestBody LoginRequest request) {
        User user = userService.login(request.getCode());
        return Result.success(user);
    }

    @PostMapping("/send-sms")
    public Result<Void> sendSms(@Valid @RequestBody SendSmsRequest request) {
        smsService.sendCode(request.getPhone());
        return Result.success();
    }

    @PostMapping("/phone-login")
    public Result<User> phoneLogin(@Valid @RequestBody PhoneLoginRequest request) {
        User user = userService.loginByPhone(request.getPhone(), request.getCode());
        return Result.success(user);
    }
}
