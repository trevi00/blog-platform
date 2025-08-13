package com.blog.controller;

import com.blog.dto.PageResponse;
import com.blog.dto.PostResponse;
import com.blog.service.PostService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/search")
@RequiredArgsConstructor
@Tag(name = "Search", description = "검색 관련 API")
public class SearchController {

    private final PostService postService;

    @GetMapping
    @Operation(summary = "게시글 검색", description = "제목이나 내용으로 게시글을 검색합니다")
    @ApiResponse(responseCode = "200", description = "검색 성공")
    public ResponseEntity<PageResponse<PostResponse>> searchPosts(
            @Parameter(description = "검색 키워드") @RequestParam String keyword,
            @Parameter(description = "페이지 번호") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "10") int size) {
        
        log.info("게시글 검색: keyword={}, page={}, size={}", keyword, page, size);
        PageResponse<PostResponse> response = postService.searchPosts(keyword, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/tags/{tag}")
    @Operation(summary = "태그별 게시글 조회", description = "특정 태그를 포함한 게시글을 조회합니다")
    @ApiResponse(responseCode = "200", description = "조회 성공")
    public ResponseEntity<PageResponse<PostResponse>> getPostsByTag(
            @Parameter(description = "태그명") @PathVariable String tag,
            @Parameter(description = "페이지 번호") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "10") int size) {
        
        log.info("태그별 게시글 조회: tag={}, page={}, size={}", tag, page, size);
        PageResponse<PostResponse> response = postService.getPostsByTag(tag, page, size);
        return ResponseEntity.ok(response);
    }
}