package com.postit.repository;

import com.postit.domain.JokeTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface JokeTemplateRepository extends JpaRepository<JokeTemplate, Long> {

    @Query(value = "SELECT * FROM jokes ORDER BY RANDOM() LIMIT 1", nativeQuery = true)
    JokeTemplate findRandom();
}
