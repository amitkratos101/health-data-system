package com.healthcare;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class HealthcareApplication {

    public static void main(String[] args) {
        SpringApplication.run(HealthcareApplication.class, args);
        System.out.println("=================================================================");
        System.out.println(" Health Data Management and Informatics System Started!");
        System.out.println(" Application URL : http://localhost:8080");
        System.out.println(" REST API Base   : http://localhost:8080/api");
        System.out.println(" Default Logins  : admin / admin123  (Role: ADMIN)");
        System.out.println("                   staff / staff123  (Role: STAFF)");
        System.out.println("=================================================================");
    }
}
