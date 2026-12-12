package com.vrs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Application {
    public static void main(String[] args) {
        System.out.println("[Application] Starting Vehicle Rental Web Server...");
        SpringApplication.run(Application.class, args);
    }
}
