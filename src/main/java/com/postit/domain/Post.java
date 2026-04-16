package com.postit.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "posts")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(nullable = false)
    private byte[] photo;

    @Column(length = 255)
    private String location;

    private Double latitude;

    private Double longitude;

    @Column(nullable = false, length = 500)
    private String joke;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public Post() {}

    public Post(byte[] photo, String location, Double latitude, Double longitude,
                String joke, LocalDateTime createdAt) {
        this.photo = photo;
        this.location = location;
        this.latitude = latitude;
        this.longitude = longitude;
        this.joke = joke;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public byte[] getPhoto() { return photo; }
    public void setPhoto(byte[] photo) { this.photo = photo; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getJoke() { return joke; }
    public void setJoke(String joke) { this.joke = joke; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
