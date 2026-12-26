package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("article")
public class Article extends BaseEntity {
    private Long categoryId;
    private String title;
    private String summary;
    private String content;
    private String coverImage;
    private Long authorId;
    private String authorName;
    private String source;
    /** DRAFT / PUBLISHED / OFFLINE */
    private String status;
    private Integer isTop;
    private Integer viewCount;
    private Integer likeCount;
    private LocalDateTime publishTime;
}
