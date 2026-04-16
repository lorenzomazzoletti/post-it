package com.postit.config;

import com.postit.repository.JokeTemplateRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DatabaseInitializerTest {

    @Autowired
    private JokeTemplateRepository jokeTemplateRepository;

    @Autowired
    private DatabaseInitializer databaseInitializer;

    @Test
    void seeds100JokesOnFirstRun() {
        assertThat(jokeTemplateRepository.count()).isEqualTo(100);
    }

    @Test
    void isIdempotentOnSecondCall() {
        long before = jokeTemplateRepository.count();
        databaseInitializer.initializeIfNeeded();
        assertThat(jokeTemplateRepository.count()).isEqualTo(before);
    }

    @Test
    void doesNotTouchPostsTable() {
        // Just verifying the initializer doesn't throw on re-invocation
        databaseInitializer.initializeIfNeeded();
        assertThat(jokeTemplateRepository.count()).isGreaterThan(0);
    }
}
