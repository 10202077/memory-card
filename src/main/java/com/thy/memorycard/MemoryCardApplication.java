package com.thy.memorycard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableAsync
@EnableScheduling
@SpringBootApplication
public class MemoryCardApplication {

    public static void main(String[] args) {
        SpringApplication.run(MemoryCardApplication.class, args);
    }

}
