package com.postit.repository;

import com.postit.domain.JokeTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class JokeTemplateRepositoryTest {

    @Autowired
    private JokeTemplateRepository jokeTemplateRepository;

    @BeforeEach
    void seedOnce() {
        if (jokeTemplateRepository.count() == 0) {
            jokeTemplateRepository.save(new JokeTemplate("You went to {place}. Bold move."));
            jokeTemplateRepository.save(new JokeTemplate("{place} survived the visit. This time."));
        }
    }

    @Test
    void findRandomReturnsNonNullTemplate() {
        JokeTemplate result = jokeTemplateRepository.findRandom();
        assertThat(result).isNotNull();
        assertThat(result.getTemplate()).contains("{place}");
    }

    @Test
    void countReflectsSeededRows() {
        assertThat(jokeTemplateRepository.count()).isGreaterThanOrEqualTo(2);
    }
}
