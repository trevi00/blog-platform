package com.blog.service;

import com.blog.dto.CommentCreateRequest;
import com.blog.dto.CommentResponse;
import com.blog.dto.CommentUpdateRequest;
import com.blog.dto.PageResponse;
import com.blog.entity.Comment;
import com.blog.entity.Post;
import com.blog.entity.User;
import com.blog.exception.AccessDeniedException;
import com.blog.exception.ResourceNotFoundException;
import com.blog.repository.CommentRepository;
import com.blog.repository.PostRepository;
import com.blog.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;

    @Transactional
    public CommentResponse createComment(CommentCreateRequest request) {
        User author = getCurrentUser();
        Post post = postRepository.findByIdAndPublishedTrue(request.getPostId())
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + request.getPostId()));

        Comment parent = null;
        if (request.getParentId() != null) {
            parent = commentRepository.findById(request.getParentId())
                    .orElseThrow(() -> new ResourceNotFoundException("부모 댓글을 찾을 수 없습니다: " + request.getParentId()));
            
            // 대댓글의 대댓글은 허용하지 않음 (최대 2단계)
            if (parent.getDepth() >= 1) {
                throw new IllegalArgumentException("대댓글의 대댓글은 작성할 수 없습니다");
            }
        }

        Comment comment = Comment.builder()
                .content(request.getContent())
                .post(post)
                .author(author)
                .parent(parent)
                .build();

        Comment savedComment = commentRepository.save(comment);
        log.info("댓글 작성 완료: commentId={}, postId={}, authorId={}, isReply={}", 
                 savedComment.getId(), post.getId(), author.getId(), savedComment.isReply());

        return CommentResponse.fromWithoutChildren(savedComment);
    }

    public List<CommentResponse> getCommentsByPost(Long postId) {
        Post post = postRepository.findByIdAndPublishedTrue(postId)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + postId));

        List<Comment> topLevelComments = commentRepository.findTopLevelCommentsWithChildrenByPost(post);
        
        return topLevelComments.stream()
                .map(CommentResponse::from)
                .collect(Collectors.toList());
    }

    public PageResponse<CommentResponse> getCommentsByPostPaged(Long postId, int page, int size) {
        Post post = postRepository.findByIdAndPublishedTrue(postId)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + postId));

        Pageable pageable = PageRequest.of(page, size);
        Page<Comment> comments = commentRepository.findTopLevelCommentsByPost(post, pageable);
        
        // 각 댓글의 자식 댓글들도 함께 로드
        Page<CommentResponse> commentResponses = comments.map(comment -> {
            // 자식 댓글들을 별도로 조회하여 설정
            List<Comment> children = commentRepository.findRepliesByParent(comment);
            comment.getChildren().addAll(children);
            return CommentResponse.from(comment);
        });

        return PageResponse.from(commentResponses);
    }

    @Transactional
    public CommentResponse updateComment(Long commentId, CommentUpdateRequest request) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("댓글을 찾을 수 없습니다: " + commentId));

        User currentUser = getCurrentUser();
        validateCommentOwnership(comment, currentUser);

        if (comment.getDeleted()) {
            throw new IllegalStateException("삭제된 댓글은 수정할 수 없습니다");
        }

        comment.updateContent(request.getContent());
        log.info("댓글 수정 완료: commentId={}, authorId={}", commentId, currentUser.getId());

        return CommentResponse.fromWithoutChildren(comment);
    }

    @Transactional
    public void deleteComment(Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("댓글을 찾을 수 없습니다: " + commentId));

        User currentUser = getCurrentUser();
        validateCommentOwnership(comment, currentUser);

        if (comment.hasReplies()) {
            // 자식 댓글이 있는 경우 soft delete
            comment.delete();
            log.info("댓글 soft delete: commentId={} (자식 댓글 존재)", commentId);
        } else {
            // 자식 댓글이 없는 경우 완전 삭제
            commentRepository.delete(comment);
            log.info("댓글 완전 삭제: commentId={}", commentId);
        }
    }

    public PageResponse<CommentResponse> getMyComments(int page, int size) {
        User currentUser = getCurrentUser();
        Pageable pageable = PageRequest.of(page, size);
        Page<Comment> comments = commentRepository.findByAuthorAndDeletedFalseOrderByCreatedAtDesc(currentUser, pageable);
        Page<CommentResponse> commentResponses = comments.map(CommentResponse::fromWithoutChildren);
        return PageResponse.from(commentResponses);
    }

    public long getCommentCount(Long postId) {
        Post post = postRepository.findByIdAndPublishedTrue(postId)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + postId));
        return commentRepository.countByPostAndDeletedFalse(post);
    }

    public List<CommentResponse> getRecentComments(Long postId, int limit) {
        Post post = postRepository.findByIdAndPublishedTrue(postId)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + postId));

        Pageable pageable = PageRequest.of(0, limit);
        List<Comment> comments = commentRepository.findRecentCommentsByPost(post, pageable);
        
        return comments.stream()
                .map(CommentResponse::fromWithoutChildren)
                .collect(Collectors.toList());
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("인증되지 않은 사용자입니다");
        }

        String username = authentication.getName();
        return userRepository.findByUsernameAndActive(username, true)
                .orElseThrow(() -> new IllegalStateException("현재 사용자를 찾을 수 없습니다"));
    }

    private void validateCommentOwnership(Comment comment, User currentUser) {
        if (!comment.getAuthor().getId().equals(currentUser.getId()) && 
            !currentUser.getRole().equals(User.Role.ADMIN)) {
            throw new AccessDeniedException("댓글에 대한 권한이 없습니다");
        }
    }
}