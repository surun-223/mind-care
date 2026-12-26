package com.mindcare.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.mindcare.common.Result;
import com.mindcare.dto.ArticleSaveDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.entity.ArticleCategory;
import com.mindcare.security.RequirePermission;
import com.mindcare.service.ArticleService;
import com.mindcare.vo.ArticleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "资讯管理")
@RestController
@RequestMapping("/article")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    @Operation(summary = "资讯分类")
    @GetMapping("/categories")
    public Result<List<ArticleCategory>> categories() {
        return Result.ok(articleService.categories());
    }

    @Operation(summary = "资讯列表：分类检索 + 关键词 + 分页，走 Redis 缓存")
    @GetMapping("/list")
    public Result<IPage<ArticleVO>> list(@RequestParam(required = false) Integer categoryId, PageQuery query) {
        return Result.ok(articleService.list(categoryId, query));
    }

    @Operation(summary = "资讯详情（阅读量自增）")
    @GetMapping("/{id}")
    public Result<ArticleVO> detail(@PathVariable Long id) {
        return Result.ok(articleService.detail(id));
    }

    @Operation(summary = "发布/编辑资讯")
    @PostMapping("/save")
    @RequirePermission("article:publish")
    public Result<Void> save(@Valid @RequestBody ArticleSaveDTO dto) {
        articleService.save(dto);
        return Result.ok();
    }

    @Operation(summary = "下架资讯")
    @PostMapping("/offline/{id}")
    @RequirePermission("article:publish")
    public Result<Void> offline(@PathVariable Long id) {
        articleService.offline(id);
        return Result.ok();
    }
}
