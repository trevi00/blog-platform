package com.blog.dto;

import com.blog.entity.Post;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
public class PostResponse {
    
    private Long id;
    private String title;
    private String content;
    private String summary;
    private UserResponse author;
    private String status;
    private Boolean published;
    private LocalDateTime publishedAt;
    private Long viewCount;
    private Long commentCount;
    private List<String> tags;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PostResponse from(Post post) {
        return PostResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .content(post.getContent())
                .summary(post.getSummary())
                .author(UserResponse.from(post.getAuthor()))
                .status(post.getStatus().name())
                .published(post.getPublished())
                .publishedAt(post.getPublishedAt())
                .viewCount(post.getViewCount())
                .commentCount(post.getComments() != null ? 
                            (long) post.getComments().size() : 0L)
                .tags(post.getTags() != null ? 
                      Arrays.asList(post.getTags().split(",")) : 
                      List.of())
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .build();
    }

    public static PostResponse fromSummary(Post post) {
        return PostResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .summary(post.getSummary())
                .author(UserResponse.from(post.getAuthor()))
                .status(post.getStatus().name())
                .published(post.getPublished())
                .publishedAt(post.getPublishedAt())
                .viewCount(post.getViewCount())
                .commentCount(post.getComments() != null ? 
                            (long) post.getComments().size() : 0L)
                .tags(post.getTags() != null ? 
                      Arrays.asList(post.getTags().split(",")) : 
                      List.of())
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .build();
    }
}