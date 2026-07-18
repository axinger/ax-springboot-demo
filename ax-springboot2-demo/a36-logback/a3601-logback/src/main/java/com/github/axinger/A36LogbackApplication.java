package com.github.axinger;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.Schedules;

/**
 * @author xing
 */
@EnableScheduling
@SpringBootApplication
public class A36LogbackApplication {

    public static void main(String[] args) {
        SpringApplication.run(A36LogbackApplication.class, args);
    }
}
