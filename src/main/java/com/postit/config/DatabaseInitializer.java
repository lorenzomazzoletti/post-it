package com.postit.config;

import com.postit.repository.JokeTemplateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class DatabaseInitializer implements ApplicationRunner {

    private final JokeTemplateRepository jokeTemplateRepository;
    private final JdbcTemplate jdbcTemplate;

    @Autowired
    public DatabaseInitializer(JokeTemplateRepository jokeTemplateRepository,
                                JdbcTemplate jdbcTemplate) {
        this.jokeTemplateRepository = jokeTemplateRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        initializeIfNeeded();
    }

    public void initializeIfNeeded() {
        if (jokeTemplateRepository.count() > 0) {
            return;
        }
        seedJokes();
    }

    private void seedJokes() {
        try {
            ClassPathResource resource = new ClassPathResource("jokes.sql");
            String sql = resource.getContentAsString(StandardCharsets.UTF_8);
            // Split on statement boundaries and execute each insert individually
            String[] statements = sql.split(";\\s*\\n");
            for (String statement : statements) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    jdbcTemplate.execute(trimmed);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to load jokes.sql from classpath", e);
        }
    }
}
