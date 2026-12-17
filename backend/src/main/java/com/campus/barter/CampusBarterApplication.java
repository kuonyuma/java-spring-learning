package com.campus.barter;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CampusBarterApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusBarterApplication.class, args);
    }
}
