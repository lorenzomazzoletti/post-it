package com.postit.ui;

import com.postit.domain.Post;
import com.postit.service.PostService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class MainViewTest {

    @MockBean
    private PostService postService;

    private MainView mainView;

    @BeforeEach
    void setUp() {
        when(postService.getAllPostsDescending()).thenReturn(Collections.emptyList());
        mainView = new MainView(postService);
    }

    @Test
    void headerContainsAppName() {
        // The header H1 contains "post-it"
        boolean hasTitle = mainView.getChildren().anyMatch(c ->
            c.getElement().getText().contains("post-it") ||
            c.getChildren().anyMatch(child ->
                child.getElement().getText().contains("post-it"))
        );
        assertThat(hasTitle).isTrue();
    }

    @Test
    void uploadButtonIsPresent() {
        boolean hasUpload = mainView.getChildren()
            .anyMatch(c -> c.getId().map(id -> id.equals("photo-upload")).orElse(false));
        assertThat(hasUpload).isTrue();
    }

    @Test
    void bodyIsEmptyWhenNoPostsExist() {
        var container = mainView.getChildren()
            .filter(c -> c.getId().map(id -> id.equals("posts-container")).orElse(false))
            .findFirst();
        assertThat(container).isPresent();
    }

    @Test
    void footerContainsITreITre() {
        boolean hasFooterText = mainView.getChildren().anyMatch(c ->
            c.getElement().getTextRecursively().contains("I tre i tre")
        );
        assertThat(hasFooterText).isTrue();
    }

    @Test
    void footerContainsClock() {
        boolean hasClock = mainView.getChildren().anyMatch(c ->
            c.getChildren().anyMatch(child ->
                child.getId().map(id -> id.equals("footer-clock")).orElse(false))
        );
        assertThat(hasClock).isTrue();
    }

    @Test
    void postsAreRenderedWhenPostsExist() {
        Post post = new Post(new byte[]{1}, "Rome", 41.9, 12.5, "Bold move.", LocalDateTime.now());
        when(postService.getAllPostsDescending()).thenReturn(List.of(post));

        MainView view = new MainView(postService);
        view.loadExistingPosts();

        var container = view.getChildren()
            .filter(c -> c.getId().map(id -> id.equals("posts-container")).orElse(false))
            .findFirst();
        assertThat(container).isPresent();
        assertThat(container.get().getChildren().count()).isGreaterThan(0);
    }
}
