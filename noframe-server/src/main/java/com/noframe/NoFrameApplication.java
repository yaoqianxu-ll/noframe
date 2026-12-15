package com.noframe;

import org.apache.ibatis.annotations.Mapper;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * NOFRAME 个人数字实验室后端服务入口。
 */
@SpringBootApplication
@EnableScheduling
@EnableAsync
@ConfigurationPropertiesScan
@MapperScan(basePackages = "com.noframe", annotationClass = Mapper.class)
public class NoFrameApplication {

    public static void main(String[] args) {
        SpringApplication.run(NoFrameApplication.class, args);
    }
}
