package com.blog.service;

import com.blog.dto.*;
import com.blog.entity.Post;
import com.blog.entity.User;
import com.blog.exception.AccessDeniedException;
import com.blog.exception.ResourceNotFoundException;
import com.blog.repository.PostRepository;
import com.blog.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;

    @Transactional
    @CacheEvict(value = {"posts", "popularPosts"}, allEntries = true)
    public PostResponse createPost(PostCreateRequest request) {
        User author = getCurrentUser();
        log.info("게시글 작성 시도: authorId={}, title={}", author.getId(), request.getTitle());

        Post post = Post.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .summary(request.getSummary())
                .tags(request.getTags())
                .author(author)
                .status(request.getPublish() ? Post.PostStatus.PUBLISHED : Post.PostStatus.DRAFT)
                .published(request.getPublish())
                .publishedAt(request.getPublish() ? java.time.LocalDateTime.now() : null)
                .build();

        Post savedPost = postRepository.save(post);
        log.info("게시글 작성 완료: postId={}, published={}", savedPost.getId(), savedPost.getPublished());

        return PostResponse.from(savedPost);
    }

    @Cacheable(value = "posts", key = "'page_' + #page + '_size_' + #size + '_sort_' + #sort")
    public PageResponse<PostResponse> getPosts(int page, int size, String sort) {
        Pageable pageable = createPageable(page, size, sort);
        Page<Post> posts = postRepository.findByPublishedTrueOrderByPublishedAtDesc(pageable);
        Page<PostResponse> postResponses = posts.map(PostResponse::fromSummary);
        return PageResponse.from(postResponses);
    }

    @Transactional
    @Cacheable(value = "post", key = "#id", unless = "#result == null")
    public PostResponse getPost(Long id) {
        Post post = postRepository.findByIdAndPublishedTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + id));

        postRepository.incrementViewCount(id);
        log.debug("게시글 조회: postId={}, 조회수 증가", id);

        return PostResponse.from(post);
    }

    public PostResponse getPostForEdit(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + id));

        User currentUser = getCurrentUser();
        validatePostOwnership(post, currentUser);

        return PostResponse.from(post);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "post", key = "#id"),
        @CacheEvict(value = {"posts", "popularPosts"}, allEntries = true)
    })
    public PostResponse updatePost(Long id, PostUpdateRequest request) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + id));

        User currentUser = getCurrentUser();
        validatePostOwnership(post, currentUser);

        post.updatePost(request.getTitle(), request.getContent(), request.getSummary(), request.getTags());
        
        log.info("게시글 수정 완료: postId={}, authorId={}", post.getId(), currentUser.getId());
        return PostResponse.from(post);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "post", key = "#id"),
        @CacheEvict(value = {"posts", "popularPosts"}, allEntries = true)
    })
    public void deletePost(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + id));

        User currentUser = getCurrentUser();
        validatePostOwnership(post, currentUser);

        postRepository.delete(post);
        log.info("게시글 삭제 완료: postId={}, authorId={}", id, currentUser.getId());
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "post", key = "#id"),
        @CacheEvict(value = {"posts", "popularPosts"}, allEntries = true)
    })
    public PostResponse publishPost(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + id));

        User currentUser = getCurrentUser();
        validatePostOwnership(post, currentUser);

        post.publish();
        log.info("게시글 발행: postId={}", id);

        return PostResponse.from(post);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "post", key = "#id"),
        @CacheEvict(value = {"posts", "popularPosts"}, allEntries = true)
    })
    public PostResponse unpublishPost(Long id) {
        Post post = postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("게시글을 찾을 수 없습니다: " + id));

        User currentUser = getCurrentUser();
        validatePostOwnership(post, currentUser);

        post.unpublish();
        log.info("게시글 발행 취소: postId={}", id);

        return PostResponse.from(post);
    }

    public PageResponse<PostResponse> getMyPosts(int page, int size, String sort) {
        User currentUser = getCurrentUser();
        Pageable pageable = createPageable(page, size, sort);
        Page<Post> posts = postRepository.findByAuthorOrderByCreatedAtDesc(currentUser, pageable);
        Page<PostResponse> postResponses = posts.map(PostResponse::fromSummary);
        return PageResponse.from(postResponses);
    }

    public PageResponse<PostResponse> searchPosts(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Post> posts = postRepository.findByKeywordInTitleOrContent(keyword, pageable);
        Page<PostResponse> postResponses = posts.map(PostResponse::fromSummary);
        return PageResponse.from(postResponses);
    }

    public PageResponse<PostResponse> getPostsByTag(String tag, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Post> posts = postRepository.findByTag(tag, pageable);
        Page<PostResponse> postResponses = posts.map(PostResponse::fromSummary);
        return PageResponse.from(postResponses);
    }

    @Cacheable(value = "popularPosts", key = "'page_' + #page + '_size_' + #size")
    public PageResponse<PostResponse> getPopularPosts(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Post> posts = postRepository.findPopularPosts(pageable);
        Page<PostResponse> postResponses = posts.map(PostResponse::fromSummary);
        return PageResponse.from(postResponses);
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

    private void validatePostOwnership(Post post, User currentUser) {
        if (!post.getAuthor().getId().equals(currentUser.getId()) && 
            !currentUser.getRole().equals(User.Role.ADMIN)) {
            throw new AccessDeniedException("게시글에 대한 권한이 없습니다");
        }
    }

    private Pageable createPageable(int page, int size, String sort) {
        Sort sortBy = Sort.by(Sort.Direction.DESC, "publishedAt");
        
        if ("title".equals(sort)) {
            sortBy = Sort.by(Sort.Direction.ASC, "title");
        } else if ("viewCount".equals(sort)) {
            sortBy = Sort.by(Sort.Direction.DESC, "viewCount");
        }

        return PageRequest.of(page, size, sortBy);
    }
}