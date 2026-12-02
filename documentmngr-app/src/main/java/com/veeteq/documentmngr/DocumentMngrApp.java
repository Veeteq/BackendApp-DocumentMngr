package com.veeteq.documentmngr;

import com.veeteq.documentmngr.config.CorsProperties;
import com.veeteq.documentmngr.config.DocumentProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({DocumentProperties.class, CorsProperties.class})
public class DocumentMngrApp {

    public static void main(String[] args) {
        SpringApplication.run(DocumentMngrApp.class, args);
    }
}
