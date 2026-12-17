package com.studentmanagement;

import com.studentmanagement.config.EnvConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class StudentManagementApplication {
    public static void main(String[] args) {
        EnvConfig.load();
        SpringApplication.run(StudentManagementApplication.class, args);
    }

}
