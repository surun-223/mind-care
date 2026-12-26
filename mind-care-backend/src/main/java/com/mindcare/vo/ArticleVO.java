package com.mindcare.vo;

import com.mindcare.entity.Article;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ArticleVO extends Article {
    private String categoryName;
}
