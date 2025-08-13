package com.blog.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "posts")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(length = 300)
    private String summary;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PostStatus status;

    @Column(nullable = false)
    private Boolean published;

    @Column
    private LocalDateTime publishedAt;

    @Column(nullable = false)
    private Long viewCount;

    @Column(length = 1000)
    private String tags;

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Comment> comments = new ArrayList<>();

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    public enum PostStatus {
        DRAFT, PUBLISHED, ARCHIVED
    }

    public void updatePost(String title, String content, String summary, String tags) {
        this.title = title;
        this.content = content;
        this.summary = summary;
        this.tags = tags;
    }

    public void publish() {
        this.status = PostStatus.PUBLISHED;
        this.published = true;
        this.publishedAt = LocalDateTime.now();
    }

    public void unpublish() {
        this.status = PostStatus.DRAFT;
        this.published = false;
        this.publishedAt = null;
    }

    public void archive() {
        this.status = PostStatus.ARCHIVED;
        this.published = false;
    }

    public void incrementViewCount() {
        this.viewCount++;
    }

    @PrePersist
    private void prePersist() {
        if (viewCount == null) {
            viewCount = 0L;
        }
        if (published == null) {
            published = false;
        }
        if (status == null) {
            status = PostStatus.DRAFT;
        }
    }
}