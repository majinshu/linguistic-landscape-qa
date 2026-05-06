package com.llqa;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan(basePackages = "com.llqa.mapper.primary", sqlSessionFactoryRef = "primarySqlSessionFactory")
public class LinguisticLandscapeQaApplication {

    public static void main(String[] args) {
        SpringApplication.run(LinguisticLandscapeQaApplication.class, args);
    }
}
