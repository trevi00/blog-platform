package com.blog.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
public class FileUploadResponse {
    
    private String filename;
    private String originalFilename;
    private String contentType;
    private long size;
    private String url;
    
    public static FileUploadResponse of(String filename, String originalFilename, 
                                      String contentType, long size, String url) {
        return FileUploadResponse.builder()
                .filename(filename)
                .originalFilename(originalFilename)
                .contentType(contentType)
                .size(size)
                .url(url)
                .build();
    }
}