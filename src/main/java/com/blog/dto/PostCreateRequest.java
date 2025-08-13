package com.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PostCreateRequest {

    @NotBlank(message = "제목은 필수입니다")
    @Size(max = 200, message = "제목은 최대 200자까지 가능합니다")
    private String title;

    @NotBlank(message = "내용은 필수입니다")
    private String content;

    @Size(max = 300, message = "요약은 최대 300자까지 가능합니다")
    private String summary;

    @Size(max = 1000, message = "태그는 최대 1000자까지 가능합니다")
    private String tags;

    private Boolean publish = false;
}