package com.labedit.service;

import com.labedit.common.exception.BusinessException;
import com.labedit.config.JwtUtil;
import com.labedit.dto.AdminLoginRequest;
import com.labedit.entity.AdminUser;
import com.labedit.entity.User;
import com.labedit.repository.AdminUserRepository;
import com.labedit.repository.RecordRepository;
import com.labedit.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

@Service
public class AdminService {

    private final AdminUserRepository adminUserRepository;
    private final UserRepository userRepository;
    private final RecordRepository recordRepository;
    private final JwtUtil jwtUtil;

    public AdminService(AdminUserRepository adminUserRepository,
                        UserRepository userRepository,
                        RecordRepository recordRepository,
                        JwtUtil jwtUtil) {
        this.adminUserRepository = adminUserRepository;
        this.userRepository = userRepository;
        this.recordRepository = recordRepository;
        this.jwtUtil = jwtUtil;
    }

    public String login(AdminLoginRequest request) {
        AdminUser admin = adminUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BusinessException("用户名或密码错误"));

        String hashed = md5(request.getPassword());
        if (!admin.getPassword().equals(hashed)) {
            throw new BusinessException("用户名或密码错误");
        }

        return jwtUtil.generateToken(admin.getId(), admin.getUsername());
    }

    public List<Map<String, Object>> listUsers() {
        List<User> users = userRepository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (User user : users) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", user.getId());
            map.put("nickname", user.getNickname());
            map.put("phone", user.getPhone());
            map.put("lastActiveTime", user.getLastActiveTime());
            map.put("recordCount", recordRepository.countByUserId(user.getId()));
            map.put("createdAt", user.getCreatedAt());
            result.add(map);
        }
        return result;
    }

    /**
     * 获取系统活跃度统计。
     * 返回: 总用户数、总记录数、近7天活跃用户数、近7天记录数
     */
    public Map<String, Object> getActivityStats() {
        long totalUsers = userRepository.count();
        long totalRecords = recordRepository.count();
        long recentActiveUsers = recordRepository.countByDateRangeGroupByDate(
                new java.util.Date().toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate().minusDays(7).atStartOfDay(),
                java.time.LocalDateTime.now()
        ).size();
        long recentRecords = recordRepository.countByCreatedAtAfter(
                java.time.LocalDateTime.now().minusDays(7));

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUsers", totalUsers);
        stats.put("totalRecords", totalRecords);
        stats.put("recentActiveUsers", recentActiveUsers);
        stats.put("recent7dRecords", recentRecords);
        return stats;
    }

    @Transactional
    public void initDefaultAdmin() {
        if (adminUserRepository.count() == 0) {
            AdminUser admin = new AdminUser();
            admin.setUsername("admin");
            admin.setPassword(md5("admin123"));
            admin.setNickname("超级管理员");
            adminUserRepository.save(admin);
        }
    }

    private String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }
}
