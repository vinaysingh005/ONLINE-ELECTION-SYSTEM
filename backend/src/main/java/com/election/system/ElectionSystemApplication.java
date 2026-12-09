package com.election.system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ElectionSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(ElectionSystemApplication.class, args);
    }
}
