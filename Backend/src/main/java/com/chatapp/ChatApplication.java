package com.chatapp;

import com.chatapp.repository.UserRepository;
import com.chatapp.service.FileService;
import jakarta.annotation.PostConstruct;
import java.util.TimeZone;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ChatApplication {

    private static final Logger log = LoggerFactory.getLogger(ChatApplication.class);

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(ChatApplication.class, args);
        log.info("Application started...");
    }

    @PostConstruct
    public void initTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
    }

    @Bean
    CommandLineRunner initApp(FileService storageService, UserRepository userRepository) {
        return args -> {
            storageService.init();
            int resetCount = userRepository.markAllUsersOffline();
            if (resetCount > 0) {
                log.info("Reset {} stale online user statuses on startup", resetCount);
            }
        };
    }
}
