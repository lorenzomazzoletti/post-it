package com.postit.ui;

import com.postit.domain.Post;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PostCardTest {

    @Test
    void showsLocationUnavailableWhenGpsIsNull() {
        Post post = new Post(new byte[]{1, 2, 3}, null, null, null,
            "You went to this mysterious location. Bold move.", LocalDateTime.now());
        PostCard card = new PostCard();
        card.setLoaded(post);

        boolean hasNotice = card.getChildren().anyMatch(c ->
            c.getChildren().anyMatch(row ->
                row.getChildren().anyMatch(section ->
                    section.getId().map(id -> id.equals("location-unavailable")).orElse(false))));
        assertThat(hasNotice).isTrue();
    }

    @Test
    void showsJokeTextWhenLoaded() {
        Post post = new Post(new byte[]{1}, "Rome", 41.9, 12.5,
            "You went to Rome and all we got was this post.", LocalDateTime.now());
        PostCard card = new PostCard();
        card.setLoaded(post);

        boolean hasJoke = card.getChildren().anyMatch(c ->
            c.getChildren().anyMatch(row ->
                row.getChildren().anyMatch(section ->
                    section.getId().map(id -> id.equals("joke-text")).orElse(false))));
        assertThat(hasJoke).isTrue();
    }

    @Test
    void startingStateIsLoadingSpinner() {
        PostCard card = new PostCard();
        // In loading state, the card contains a progress bar (no joke-text, no location-unavailable)
        boolean hasJoke = hasDescendantWithId(card, "joke-text");
        assertThat(hasJoke).isFalse();
    }

    private boolean hasDescendantWithId(com.vaadin.flow.component.Component component, String id) {
        return component.getChildren().anyMatch(c ->
            c.getId().map(cid -> cid.equals(id)).orElse(false) || hasDescendantWithId(c, id));
    }
}
