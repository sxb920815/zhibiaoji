package com.labedit;

import com.labedit.service.AdminService;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class LabEditApplication {

    public static void main(String[] args) {
        SpringApplication.run(LabEditApplication.class, args);
    }

    @Bean
    ApplicationRunner initAdmin(AdminService adminService) {
        return args -> adminService.initDefaultAdmin();
    }
}
