package com.mindcare.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mindcare.common.BusinessException;
import com.mindcare.common.PageResult;
import com.mindcare.common.ResultCode;
import com.mindcare.dto.ArticleSaveDTO;
import com.mindcare.dto.PageQuery;
import com.mindcare.entity.Article;
import com.mindcare.entity.ArticleCategory;
import com.mindcare.mapper.ArticleCategoryMapper;
import com.mindcare.mapper.ArticleMapper;
import com.mindcare.security.SecurityUser;
import com.mindcare.service.ArticleService;
import com.mindcare.util.RedisUtil;
import com.mindcare.vo.ArticleVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements ArticleService {

    private final ArticleMapper articleMapper;
    private final ArticleCategoryMapper categoryMapper;
    private final RedisUtil redisUtil;

    @Override
    public List<ArticleCategory> categories() {
        return categoryMapper.selectList(Wrappers.<ArticleCategory>lambdaQuery()
                .eq(ArticleCategory::getStatus, 1).orderByAsc(ArticleCategory::getSort));
    }

    @Override
    @SuppressWarnings("unchecked")
    public IPage<ArticleVO> list(Integer categoryId, PageQuery query) {
        String status = query.getStatus() == null ? "PUBLISHED" : query.getStatus();
        String cacheKey = RedisUtil.Keys.ARTICLE_LIST + categoryId + ":" + status + ":"
                + query.getPage() + ":" + query.getSize() + ":" + query.getKeyword();
        PageResult<?> cached = redisUtil.get(cacheKey, PageResult.class);
        if (cached != null) {
            Page<ArticleVO> hit = new Page<>(cached.getPage(), cached.getSize(), cached.getTotal());
            hit.setRecords((List<ArticleVO>) cached.getRecords());
            return hit;
        }

        IPage<Article> page = articleMapper.selectPage(
                new Page<>(query.getPage(), query.getSize()),
                Wrappers.<Article>lambdaQuery()
                        .eq(Article::getStatus, status)
                        .eq(categoryId != null, Article::getCategoryId, categoryId)
                        .and(query.getKeyword() != null, w -> w
                                .like(Article::getTitle, query.getKeyword())
                                .or().like(Article::getSummary, query.getKeyword()))
                        .orderByDesc(Article::getIsTop, Article::getPublishTime));
        IPage<ArticleVO> voPage = page.convert(this::toVO);
        redisUtil.set(cacheKey, PageResult.of(voPage, Function.identity()), Duration.ofMinutes(5));
        return voPage;
    }

    @Override
    public ArticleVO detail(Long id) {
        String cacheKey = RedisUtil.Keys.ARTICLE_DETAIL + id;
        ArticleVO cached = redisUtil.get(cacheKey, ArticleVO.class);
        if (cached != null) {
            articleMapper.incrementView(id);
            cached.setViewCount(cached.getViewCount() == null ? 1 : cached.getViewCount() + 1);
            redisUtil.set(cacheKey, cached, Duration.ofMinutes(10));
            return cached;
        }
        Article article = articleMapper.selectById(id);
        if (article == null || "OFFLINE".equals(article.getStatus())) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        articleMapper.incrementView(id);
        ArticleVO vo = toVO(article);
        vo.setViewCount(article.getViewCount() == null ? 1 : article.getViewCount() + 1);
        redisUtil.set(cacheKey, vo, Duration.ofMinutes(10));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(ArticleSaveDTO dto) {
        Article article = dto.getId() == null ? new Article() : articleMapper.selectById(dto.getId());
        if (dto.getId() != null && article == null) {
            throw new BusinessException(ResultCode.ARTICLE_NOT_FOUND);
        }
        article.setCategoryId(dto.getCategoryId());
        article.setTitle(dto.getTitle());
        article.setSummary(dto.getSummary());
        article.setContent(dto.getContent());
        article.setCoverImage(dto.getCoverImage());
        article.setSource(dto.getSource());
        article.setStatus(dto.getStatus() == null ? "DRAFT" : dto.getStatus());
        article.setIsTop(dto.getIsTop() == null ? 0 : dto.getIsTop());
        if ("PUBLISHED".equals(article.getStatus()) && article.getPublishTime() == null) {
            article.setPublishTime(LocalDateTime.now());
        }
        if (article.getId() == null) {
            SecurityUser user = currentUser();
            article.setAuthorId(user.getUserId());
            article.setAuthorName(user.getRealName() == null ? user.getUsername() : user.getRealName());
            article.setViewCount(0);
            article.setLikeCount(0);
            articleMapper.insert(article);
        } else {
            articleMapper.updateById(article);
        }
        clearCache();
    }

    @Override
    public void offline(Long id) {
        Article update = new Article();
        update.setId(id);
        update.setStatus("OFFLINE");
        articleMapper.updateById(update);
        clearCache();
    }

    private ArticleVO toVO(Article article) {
        ArticleVO vo = new ArticleVO();
        BeanUtils.copyProperties(article, vo);
        ArticleCategory category = categoryMapper.selectById(article.getCategoryId());
        vo.setCategoryName(category == null ? null : category.getCategoryName());
        return vo;
    }

    private void clearCache() {
        redisUtil.deleteByPattern(RedisUtil.Keys.ARTICLE_LIST + "*");
        redisUtil.deleteByPattern(RedisUtil.Keys.ARTICLE_DETAIL + "*");
    }

    private SecurityUser currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof SecurityUser user)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return user;
    }
}
