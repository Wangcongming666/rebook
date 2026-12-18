package com.rednote.domain.note;

import java.time.LocalDateTime;

public class Topic {
    private Long id;
    private String name;
    private String description;
    private int noteCount;
    private double hotScore;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getNoteCount() { return noteCount; }
    public void setNoteCount(int noteCount) { this.noteCount = noteCount; }
    public double getHotScore() { return hotScore; }
    public void setHotScore(double hotScore) { this.hotScore = hotScore; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
