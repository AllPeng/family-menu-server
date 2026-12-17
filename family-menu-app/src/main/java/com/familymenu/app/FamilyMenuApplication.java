package com.familymenu.app;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 *
 * @description:
 * @author: wangweipeng
 * @create: 2026-12-16 13:34
 **/

@SpringBootApplication(scanBasePackages = "com.familymenu")
@MapperScan(basePackages = {"com.familymenu.business", "com.familymenu.system"}, annotationClass = Mapper.class)
public class FamilyMenuApplication {
    public static void main(String[] args) {
        SpringApplication.run(FamilyMenuApplication.class, args);
    }
}

