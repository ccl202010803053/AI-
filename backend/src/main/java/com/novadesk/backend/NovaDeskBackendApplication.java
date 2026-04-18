package com.novadesk.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableJpaAuditing
@SpringBootApplication
public class NovaDeskBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(NovaDeskBackendApplication.class, args);
    }
}
