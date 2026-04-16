package com.postit;

import com.postit.domain.Post;
import com.postit.repository.PostRepository;
import com.postit.service.PostService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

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
@Transactional
class PostIntegrationTest {

    @Autowired
    private PostService postService;

    @Autowired
    private PostRepository postRepository;

    @MockBean
    private com.postit.service.GeocodingService geocodingService;

    @Test
    void uploadPhotoCreatesPersistedPost() throws Exception {
        when(geocodingService.resolvePlaceName(anyDouble(), anyDouble())).thenReturn("Rome");
        byte[] imageBytes = loadFixture("fixtures/test-photo-gps.jpg");

        long before = postRepository.count();
        Post post = postService.createPost(imageBytes);

        assertThat(postRepository.count()).isEqualTo(before + 1);
        assertThat(post.getId()).isNotNull();
        assertThat(post.getJoke()).isNotNull().isNotEmpty();
        assertThat(post.getPhoto()).isNotEmpty();
        assertThat(post.getCreatedAt()).isNotNull();
    }

    @Test
    void uploadPhotoWithNoGpsStillCreatesPost() throws Exception {
        byte[] imageBytes = loadFixture("fixtures/test-photo-no-gps.jpg");

        Post post = postService.createPost(imageBytes);

        assertThat(post.getId()).isNotNull();
        assertThat(post.getLatitude()).isNull();
        assertThat(post.getLongitude()).isNull();
        assertThat(post.getLocation()).isNull();
        assertThat(post.getJoke()).contains("mysterious location");
    }

    @Test
    void getAllPostsDescendingReturnsNewestFirst() throws Exception {
        when(geocodingService.resolvePlaceName(anyDouble(), anyDouble())).thenReturn("Rome");
        postRepository.deleteAll();
        byte[] imageBytes = loadFixture("fixtures/test-photo-no-gps.jpg");

        postService.createPost(imageBytes);
        Thread.sleep(10);
        postService.createPost(imageBytes);

        List<Post> posts = postService.getAllPostsDescending();
        assertThat(posts).hasSizeGreaterThanOrEqualTo(2);
        assertThat(posts.get(0).getCreatedAt())
            .isAfterOrEqualTo(posts.get(1).getCreatedAt());
    }

    private byte[] loadFixture(String name) throws IOException, URISyntaxException {
        return Files.readAllBytes(
            Path.of(getClass().getClassLoader().getResource(name).toURI())
        );
    }
}
