package com.craveflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class CraveFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(CraveFlowApplication.class, args);
    }
}
