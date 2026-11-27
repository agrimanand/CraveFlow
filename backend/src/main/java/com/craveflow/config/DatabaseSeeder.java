package com.craveflow.config;

import com.craveflow.service.CatalogSeederService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class DatabaseSeeder {

    private final CatalogSeederService catalogSeederService;

    @PostConstruct
    public void seed() {
        try {
            catalogSeederService.seedCatalog();
        } catch (Exception ex) {
            log.error("Failed to seed catalog during startup: {}", ex.getMessage(), ex);
        }
    }
}
