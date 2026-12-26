package com.mindcare.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileVO {
    private Long id;
    private String url;
    private String originalName;
    private Long fileSize;
    private String mimeType;
}
