package com.campuscourt.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CampusCourtApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusCourtApplication.class, args);
    }

}
