package com.postit.repository;

import com.postit.domain.Post;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PostRepositoryTest {

    @Autowired
    private PostRepository postRepository;

    @Test
    void savePersistsPost() {
        Post post = new Post(
            new byte[]{1, 2, 3},
            "Rome",
            41.9028,
            12.4964,
            "You went to Rome and all we got was this post.",
            LocalDateTime.now()
        );
        Post saved = postRepository.save(post);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getPhoto()).containsExactly(1, 2, 3);
        assertThat(saved.getLocation()).isEqualTo("Rome");
    }

    @Test
    void findAllByOrderByCreatedAtDescReturnsNewestFirst() {
        LocalDateTime base = LocalDateTime.now();
        Post older = postRepository.save(new Post(new byte[]{1}, "A", 0.0, 0.0, "joke", base.minusSeconds(5)));
        Post newer = postRepository.save(new Post(new byte[]{2}, "B", 1.0, 1.0, "joke", base));

        List<Post> results = postRepository.findAllByOrderByCreatedAtDesc();
        assertThat(results).hasSizeGreaterThanOrEqualTo(2);
        assertThat(results.get(0).getId()).isEqualTo(newer.getId());
        assertThat(results.get(1).getId()).isEqualTo(older.getId());
    }

    @Test
    void postWithNullLocationIsSaved() {
        Post post = new Post(new byte[]{5}, null, null, null, "joke fallback", LocalDateTime.now());
        Post saved = postRepository.save(post);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getLocation()).isNull();
        assertThat(saved.getLatitude()).isNull();
    }
}
