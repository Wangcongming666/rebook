package com.rednote;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.rednote.infrastructure.persistence.mapper")
public class RedNoteApplication {
    public static void main(String[] args) {
        SpringApplication.run(RedNoteApplication.class, args);
    }
}
