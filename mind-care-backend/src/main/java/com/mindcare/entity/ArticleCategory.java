package com.mindcare.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("article_category")
public class ArticleCategory extends BaseEntity {
    private String categoryCode;
    private String categoryName;
    private Integer sort;
    private String description;
    private Integer status;
}
