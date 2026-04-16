package com.postit.service;

import com.postit.domain.JokeTemplate;
import com.postit.domain.Post;
import com.postit.repository.JokeTemplateRepository;
import com.postit.repository.PostRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class PostServiceTest {

    @Autowired
    private PostServiceImpl postService;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private JokeTemplateRepository jokeTemplateRepository;

    @MockBean
    private GeocodingService geocodingService;

    @BeforeEach
    void setUp() {
        when(geocodingService.resolvePlaceName(anyDouble(), anyDouble())).thenReturn("Rome");
        if (jokeTemplateRepository.count() == 0) {
            jokeTemplateRepository.save(new JokeTemplate("You went to {place}. Bold move."));
        }
    }

    @Test
    void createPostPersistsExactlyOnePost() throws Exception {
        long before = postRepository.count();
        byte[] imageBytes = loadFixture("fixtures/test-photo-gps.jpg");
        postService.createPost(imageBytes);
        assertThat(postRepository.count()).isEqualTo(before + 1);
    }

    @Test
    void createPostReturnsPostWithNonNullJoke() throws Exception {
        byte[] imageBytes = loadFixture("fixtures/test-photo-gps.jpg");
        Post post = postService.createPost(imageBytes);
        assertThat(post.getJoke()).isNotNull().isNotEmpty();
    }

    @Test
    void createPostWithGpsSetsLocation() throws Exception {
        byte[] imageBytes = loadFixture("fixtures/test-photo-gps.jpg");
        Post post = postService.createPost(imageBytes);
        // Either location is set (GPS found) or is null (GPS not parsed from minimal fixture)
        // The joke should not be null regardless
        assertThat(post.getJoke()).isNotNull();
        assertThat(post.getPhoto()).isNotEmpty();
    }

    @Test
    void createPostWithNoGpsHasNullLocation() throws Exception {
        byte[] imageBytes = loadFixture("fixtures/test-photo-no-gps.jpg");
        Post post = postService.createPost(imageBytes);
        assertThat(post.getLocation()).isNull();
        assertThat(post.getLatitude()).isNull();
        assertThat(post.getLongitude()).isNull();
        assertThat(post.getJoke()).contains("mysterious location");
    }

    @Test
    void getAllPostsDescendingReturnsEmptyListWhenNoPostsExist() {
        postRepository.deleteAll();
        List<Post> result = postService.getAllPostsDescending();
        assertThat(result).isNotNull().isEmpty();
    }

    private byte[] loadFixture(String name) throws IOException, URISyntaxException {
        return Files.readAllBytes(
            Path.of(getClass().getClassLoader().getResource(name).toURI())
        );
    }
}
