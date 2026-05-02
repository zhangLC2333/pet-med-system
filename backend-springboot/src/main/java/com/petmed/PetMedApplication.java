package com.petmed;

import com.petmed.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class PetMedApplication {

    public static void main(String[] args) {
        SpringApplication.run(PetMedApplication.class, args);
    }
}
