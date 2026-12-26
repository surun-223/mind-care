package com.mindcare.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.dto.ArticleSaveDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.entity.ArticleCategory;
import com.mindcare.vo.ArticleVO;

import java.util.List;

public interface ArticleService {
    List<ArticleCategory> categories();

    IPage<ArticleVO> list(Integer categoryId, PageQuery query);

    ArticleVO detail(Long id);

    void save(ArticleSaveDTO dto);

    void offline(Long id);
}
