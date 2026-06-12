package app;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("app.mapper")
public class DeviceManagerApplication {
    public static void main(String[] args) {
        SpringApplication.run(DeviceManagerApplication.class, args);
        System.out.println("--- 科研仪器协作与经费管理系统启动成功！ ---");
    }
}