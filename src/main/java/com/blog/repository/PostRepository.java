package com.blog.repository;

import com.blog.entity.Post;
import com.blog.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PostRepository extends JpaRepository<Post, Long> {
    
    // 발행된 게시글만 조회
    Page<Post> findByPublishedTrueOrderByPublishedAtDesc(Pageable pageable);
    
    // 특정 작성자의 게시글 조회
    Page<Post> findByAuthorOrderByCreatedAtDesc(User author, Pageable pageable);
    
    // 특정 작성자의 발행된 게시글만 조회
    Page<Post> findByAuthorAndPublishedTrueOrderByPublishedAtDesc(User author, Pageable pageable);
    
    // 발행된 게시글 중 ID로 조회
    Optional<Post> findByIdAndPublishedTrue(Long id);
    
    // 제목이나 내용으로 검색 (발행된 게시글만)
    @Query("SELECT p FROM Post p WHERE p.published = true AND " +
           "(LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(p.content) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "ORDER BY p.publishedAt DESC")
    Page<Post> findByKeywordInTitleOrContent(@Param("keyword") String keyword, Pageable pageable);
    
    // 태그로 검색 (발행된 게시글만)
    @Query("SELECT p FROM Post p WHERE p.published = true AND " +
           "LOWER(p.tags) LIKE LOWER(CONCAT('%', :tag, '%')) " +
           "ORDER BY p.publishedAt DESC")
    Page<Post> findByTag(@Param("tag") String tag, Pageable pageable);
    
    // 조회수 증가
    @Modifying
    @Query("UPDATE Post p SET p.viewCount = p.viewCount + 1 WHERE p.id = :id")
    void incrementViewCount(@Param("id") Long id);
    
    // 인기 게시글 (조회수 기준)
    @Query("SELECT p FROM Post p WHERE p.published = true ORDER BY p.viewCount DESC")
    Page<Post> findPopularPosts(Pageable pageable);
    
    // 최근 게시글
    @Query("SELECT p FROM Post p WHERE p.published = true ORDER BY p.publishedAt DESC")
    Page<Post> findRecentPosts(Pageable pageable);
}