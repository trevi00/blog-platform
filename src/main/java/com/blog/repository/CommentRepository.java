package com.blog.repository;

import com.blog.entity.Comment;
import com.blog.entity.Post;
import com.blog.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {
    
    // 특정 게시글의 최상위 댓글들 조회 (삭제되지 않은 것만)
    @Query("SELECT c FROM Comment c WHERE c.post = :post AND c.parent IS NULL ORDER BY c.createdAt ASC")
    List<Comment> findTopLevelCommentsByPost(@Param("post") Post post);
    
    // 특정 게시글의 모든 댓글 수 (삭제된 것 제외)
    @Query("SELECT COUNT(c) FROM Comment c WHERE c.post = :post AND c.deleted = false")
    long countByPostAndDeletedFalse(@Param("post") Post post);
    
    // 특정 부모 댓글의 대댓글들 조회
    @Query("SELECT c FROM Comment c WHERE c.parent = :parent AND c.deleted = false ORDER BY c.createdAt ASC")
    List<Comment> findRepliesByParent(@Param("parent") Comment parent);
    
    // 특정 사용자가 작성한 댓글들 조회
    Page<Comment> findByAuthorAndDeletedFalseOrderByCreatedAtDesc(User author, Pageable pageable);
    
    // 특정 게시글의 댓글들을 페이징하여 조회 (최상위 댓글만)
    @Query("SELECT c FROM Comment c WHERE c.post = :post AND c.parent IS NULL ORDER BY c.createdAt ASC")
    Page<Comment> findTopLevelCommentsByPost(@Param("post") Post post, Pageable pageable);
    
    // 댓글과 그 자식 댓글들을 함께 조회
    @Query("SELECT c FROM Comment c LEFT JOIN FETCH c.children WHERE c.post = :post AND c.parent IS NULL ORDER BY c.createdAt ASC")
    List<Comment> findTopLevelCommentsWithChildrenByPost(@Param("post") Post post);
    
    // 특정 댓글의 대댓글 수
    @Query("SELECT COUNT(c) FROM Comment c WHERE c.parent = :parent AND c.deleted = false")
    long countRepliesByParent(@Param("parent") Comment parent);
    
    // 댓글과 작성자 정보를 함께 조회
    @Query("SELECT c FROM Comment c JOIN FETCH c.author WHERE c.id = :id")
    Optional<Comment> findByIdWithAuthor(@Param("id") Long id);
    
    // 특정 게시글의 최근 댓글들
    @Query("SELECT c FROM Comment c WHERE c.post = :post AND c.deleted = false ORDER BY c.createdAt DESC")
    List<Comment> findRecentCommentsByPost(@Param("post") Post post, Pageable pageable);
}