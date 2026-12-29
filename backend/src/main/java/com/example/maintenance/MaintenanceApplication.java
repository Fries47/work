package com.example.maintenance;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 设备维护工单管理系统启动类
 */
@SpringBootApplication
@MapperScan("com.example.maintenance.mapper")
public class MaintenanceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MaintenanceApplication.class, args);
        System.out.println("""

                ====================================================
                  设备维护工单管理系统 启动成功！
                  接口文档(Swagger): http://localhost:8080/api/swagger-ui.html
                ====================================================
                """);
    }
}
