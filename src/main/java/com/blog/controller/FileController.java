package com.blog.controller;

import com.blog.dto.FileUploadResponse;
import com.blog.service.FileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
@Tag(name = "File", description = "파일 업로드/관리 API")
public class FileController {

    private final FileService fileService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "파일 업로드", 
        description = "이미지 파일을 업로드합니다 (jpg, jpeg, png, gif, webp 지원, 최대 10MB)",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "201", description = "업로드 성공")
    @ApiResponse(responseCode = "400", description = "잘못된 파일 또는 파일 크기 초과")
    @ApiResponse(responseCode = "401", description = "인증 필요")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<FileUploadResponse> uploadFile(
            @Parameter(description = "업로드할 파일")
            @RequestParam("file") MultipartFile file) {
        
        log.info("파일 업로드 요청: originalName={}, size={}, contentType={}", 
                file.getOriginalFilename(), file.getSize(), file.getContentType());
        
        FileUploadResponse response = fileService.uploadFile(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{filename}")
    @Operation(
        summary = "파일 삭제", 
        description = "업로드된 파일을 삭제합니다 (관리자만 가능)",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "200", description = "삭제 성공")
    @ApiResponse(responseCode = "403", description = "권한 없음")
    @ApiResponse(responseCode = "404", description = "파일을 찾을 수 없음")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> deleteFile(
            @Parameter(description = "삭제할 파일명") @PathVariable String filename) {
        
        boolean deleted = fileService.deleteFile(filename);
        
        if (deleted) {
            return ResponseEntity.ok(Map.of("message", "파일이 삭제되었습니다"));
        } else {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{filename}/exists")
    @Operation(summary = "파일 존재 확인", description = "파일이 존재하는지 확인합니다")
    @ApiResponse(responseCode = "200", description = "확인 성공")
    public ResponseEntity<Map<String, Boolean>> fileExists(
            @Parameter(description = "확인할 파일명") @PathVariable String filename) {
        
        boolean exists = fileService.fileExists(filename);
        return ResponseEntity.ok(Map.of("exists", exists));
    }

    @PostMapping(value = "/upload/multiple", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
        summary = "다중 파일 업로드", 
        description = "여러 이미지 파일을 한번에 업로드합니다",
        security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponse(responseCode = "201", description = "업로드 성공")
    @ApiResponse(responseCode = "400", description = "잘못된 파일")
    @PreAuthorize("hasRole('USER') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> uploadMultipleFiles(
            @Parameter(description = "업로드할 파일들")
            @RequestParam("files") MultipartFile[] files) {
        
        if (files.length > 5) {
            throw new IllegalArgumentException("한번에 최대 5개 파일까지 업로드 가능합니다");
        }

        java.util.List<FileUploadResponse> responses = new java.util.ArrayList<>();
        
        for (MultipartFile file : files) {
            FileUploadResponse response = fileService.uploadFile(file);
            responses.add(response);
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of(
                    "message", "파일 업로드 성공",
                    "count", responses.size(),
                    "files", responses
                ));
    }
}