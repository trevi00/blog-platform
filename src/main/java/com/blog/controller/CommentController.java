package com.blog.controller;

import com.blog.dto.CommentCreateRequest;
import com.blog.dto.CommentResponse;
import com.blog.dto.CommentUpdateRequest;
import com.blog.dto.PageResponse;
import com.blog.service.CommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/comments")
@RequiredArgsConstructor
@Tag(name = "Comment", description = "댓글 관리 API")
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    @Operation(
        summary = "댓글 작성", 
        description = "게시글에 댓글 또는 대댓글을 작성합니다",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "201", description = "댓글 작성 성공")
    @ApiResponse(responseCode = "400", description = "잘못된 요청 (대댓글의 대댓글 등)")
    @ApiResponse(responseCode = "404", description = "게시글 또는 부모 댓글을 찾을 수 없음")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<CommentResponse> createComment(@Valid @RequestBody CommentCreateRequest request) {
        CommentResponse response = commentService.createComment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/post/{postId}")
    @Operation(summary = "게시글 댓글 조회", description = "특정 게시글의 모든 댓글을 계층 구조로 조회합니다")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @ApiResponse(responseCode = "404", description = "게시글을 찾을 수 없음")
    public ResponseEntity<List<CommentResponse>> getCommentsByPost(@PathVariable Long postId) {
        List<CommentResponse> response = commentService.getCommentsByPost(postId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/post/{postId}/paged")
    @Operation(summary = "게시글 댓글 페이징 조회", description = "특정 게시글의 댓글을 페이징하여 조회합니다")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    public ResponseEntity<PageResponse<CommentResponse>> getCommentsByPostPaged(
            @PathVariable Long postId,
            @Parameter(description = "페이지 번호") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "10") int size) {
        
        PageResponse<CommentResponse> response = commentService.getCommentsByPostPaged(postId, page, size);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{commentId}")
    @Operation(
        summary = "댓글 수정", 
        description = "댓글을 수정합니다 (작성자만 가능)",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "200", description = "수정 성공")
    @ApiResponse(responseCode = "403", description = "권한 없음")
    @ApiResponse(responseCode = "404", description = "댓글을 찾을 수 없음")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<CommentResponse> updateComment(
            @PathVariable Long commentId, 
            @Valid @RequestBody CommentUpdateRequest request) {
        
        CommentResponse response = commentService.updateComment(commentId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{commentId}")
    @Operation(
        summary = "댓글 삭제", 
        description = "댓글을 삭제합니다 (작성자만 가능). 자식 댓글이 있으면 내용만 삭제되고, 없으면 완전 삭제됩니다.",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "200", description = "삭제 성공")
    @ApiResponse(responseCode = "403", description = "권한 없음")
    @ApiResponse(responseCode = "404", description = "댓글을 찾을 수 없음")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteComment(@PathVariable Long commentId) {
        commentService.deleteComment(commentId);
        return ResponseEntity.ok(Map.of("message", "댓글이 삭제되었습니다"));
    }

    @GetMapping("/my")
    @Operation(
        summary = "내 댓글 조회", 
        description = "현재 사용자가 작성한 댓글을 조회합니다",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "200", description = "조회 성공")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<PageResponse<CommentResponse>> getMyComments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        PageResponse<CommentResponse> response = commentService.getMyComments(page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/post/{postId}/count")
    @Operation(summary = "댓글 수 조회", description = "특정 게시글의 댓글 수를 조회합니다")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    public ResponseEntity<Map<String, Long>> getCommentCount(@PathVariable Long postId) {
        long count = commentService.getCommentCount(postId);
        return ResponseEntity.ok(Map.of("count", count));
    }

    @GetMapping("/post/{postId}/recent")
    @Operation(summary = "최근 댓글 조회", description = "특정 게시글의 최근 댓글을 조회합니다")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    public ResponseEntity<List<CommentResponse>> getRecentComments(
            @PathVariable Long postId,
            @Parameter(description = "조회할 댓글 수") @RequestParam(defaultValue = "5") int limit) {
        
        List<CommentResponse> response = commentService.getRecentComments(postId, limit);
        return ResponseEntity.ok(response);
    }
}