package com.postit.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "jokes")
public class JokeTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 500)
    private String template;

    public JokeTemplate() {}

    public JokeTemplate(String template) {
        this.template = template;
    }

    public Long getId() { return id; }
    public String getTemplate() { return template; }
    public void setTemplate(String template) { this.template = template; }
}
