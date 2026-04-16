package com.postit.service;

import com.postit.domain.Post;

import java.util.List;

public interface PostService {

    /**
     * Creates a new Post from the uploaded image bytes.
     * Extracts GPS, geocodes, selects a random joke, resizes photo, persists.
     * Never throws — falls back gracefully on EXIF or geocoding failures.
     *
     * @param imageBytes raw bytes of the uploaded photo
     * @return the persisted Post entity
     */
    Post createPost(byte[] imageBytes);

    /**
     * Returns all posts ordered by creation date descending (most recent first).
     *
     * @return list of Post entities; empty list if no posts exist
     */
    List<Post> getAllPostsDescending();
}
