package com.smartev;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Smart EV Charging Station Management System.
 *
 * {@code @SpringBootApplication} enables component scanning under com.smartev,
 * auto-configuration (including the DataSource used by our JDBC repositories)
 * and the embedded Tomcat web server.
 */
@SpringBootApplication
public class SmartEvApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartEvApplication.class, args);
        System.out.println("""

            ==========================================================
             SMART EV CHARGING STATION MANAGEMENT SYSTEM is running
             Open:  http://localhost:8080
             Admin login:  admin@smartev.com  /  admin123
             User  login:  rahul@smartev.com  /  user123
            ==========================================================
            """);
    }
}
