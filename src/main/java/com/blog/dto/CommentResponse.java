package com.blog.dto;

import com.blog.entity.Comment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
public class CommentResponse {
    
    private Long id;
    private String content;
    private UserResponse author;
    private Long postId;
    private Long parentId;
    private List<CommentResponse> children;
    private Boolean deleted;
    private Boolean isReply;
    private int depth;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static CommentResponse from(Comment comment) {
        return CommentResponse.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .author(comment.getDeleted() ? null : UserResponse.from(comment.getAuthor()))
                .postId(comment.getPost().getId())
                .parentId(comment.getParent() != null ? comment.getParent().getId() : null)
                .children(comment.getChildren().stream()
                          .filter(child -> !child.getDeleted())
                          .map(CommentResponse::from)
                          .collect(Collectors.toList()))
                .deleted(comment.getDeleted())
                .isReply(comment.isReply())
                .depth(comment.getDepth())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }

    public static CommentResponse fromWithoutChildren(Comment comment) {
        return CommentResponse.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .author(comment.getDeleted() ? null : UserResponse.from(comment.getAuthor()))
                .postId(comment.getPost().getId())
                .parentId(comment.getParent() != null ? comment.getParent().getId() : null)
                .children(List.of())
                .deleted(comment.getDeleted())
                .isReply(comment.isReply())
                .depth(comment.getDepth())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }
}