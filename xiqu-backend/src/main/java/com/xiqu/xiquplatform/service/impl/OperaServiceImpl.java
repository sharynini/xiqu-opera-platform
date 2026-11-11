package com.xiqu.xiquplatform.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xiqu.xiquplatform.config.CacheConfig;
import com.xiqu.xiquplatform.entity.Opera;
import com.xiqu.xiquplatform.exception.BusinessException;
import com.xiqu.xiquplatform.mapper.OperaMapper;
import com.xiqu.xiquplatform.rag.OperaKnowledgeBase;
import com.xiqu.xiquplatform.service.OperaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 剧目服务实现类
 */
@Service
public class OperaServiceImpl extends ServiceImpl<OperaMapper, Opera> implements OperaService {

    /** AI 问答知识库：剧目变更后需要让检索索引失效 */
    @Autowired
    private OperaKnowledgeBase knowledgeBase;

    @Override
    public Page<Opera> getOperaPage(Integer page, Integer size, String category, String keyword) {
        Page<Opera> pageParam = new Page<>(page, size);
        
        LambdaQueryWrapper<Opera> wrapper = new LambdaQueryWrapper<>();
        
        // 只查询上架的剧目
        wrapper.eq(Opera::getStatus, 1);
        
        // 按剧种筛选
        if (StringUtils.hasText(category)) {
            wrapper.eq(Opera::getCategory, category);
        }
        
        // 按关键词搜索（名称或剧种）
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(Opera::getName, keyword)
                    .or()
                    .like(Opera::getCategory, keyword)
            );
        }
        
        // 按创建时间倒序
        wrapper.orderByDesc(Opera::getCreatedAt);
        
        return this.page(pageParam, wrapper);
    }

    @Override
    public Opera getOperaDetail(Long id) {
        Opera opera = this.getById(id);
        
        if (opera != null) {
            // 增加浏览次数
            opera.setViewCount(opera.getViewCount() == null ? 1 : opera.getViewCount() + 1);
            this.updateById(opera);
        }
        
        return opera;
    }

    @Override
    @Cacheable(cacheNames = CacheConfig.CACHE_OPERAS_BY_CATEGORY, key = "#category")
    public List<Opera> getOperasByCategory(String category) {
        LambdaQueryWrapper<Opera> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Opera::getCategory, category);
        wrapper.eq(Opera::getStatus, 1);
        wrapper.orderByDesc(Opera::getCreatedAt);
        
        return this.list(wrapper);
    }

    @Override
    @Cacheable(cacheNames = CacheConfig.CACHE_HOT_OPERAS, key = "#limit")
    public List<Opera> getHotOperas(Integer limit) {
        LambdaQueryWrapper<Opera> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Opera::getStatus, 1)
                .orderByDesc(Opera::getViewCount)
                .last("LIMIT " + limit);
        return this.list(wrapper);
    }

    @Override
    public List<Opera> getRelatedOperas(Long operaId, Integer limit) {
        Opera opera = this.getById(operaId);
        if (opera == null) {
            return List.of();
        }
        return getRecommendByCategory(opera.getCategory(), operaId, limit);
    }

    @Override
    public List<Opera> getRecommendByCategory(String category, Long excludeId, Integer limit) {
        if (!StringUtils.hasText(category)) {
            return List.of();
        }

        LambdaQueryWrapper<Opera> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Opera::getStatus, 1)
                .eq(Opera::getCategory, category);
        if (excludeId != null) {
            wrapper.ne(Opera::getId, excludeId);
        }
        wrapper.orderByDesc(Opera::getViewCount)
                .last("LIMIT " + limit);
        return this.list(wrapper);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.CACHE_HOT_OPERAS, CacheConfig.CACHE_OPERAS_BY_CATEGORY}, allEntries = true)
    public Opera saveByAdmin(Opera opera) {
        if (opera == null || !StringUtils.hasText(opera.getName()) || !StringUtils.hasText(opera.getCategory())) {
            throw new BusinessException("剧目名称与剧种不能为空");
        }
        opera.setName(opera.getName().trim());
        opera.setCategory(opera.getCategory().trim());
        opera.setUpdatedAt(LocalDateTime.now());

        if (opera.getId() == null) {
            if (opera.getStatus() == null) {
                opera.setStatus(1);
            }
            if (opera.getViewCount() == null) {
                opera.setViewCount(0);
            }
            opera.setCreatedAt(LocalDateTime.now());
            this.save(opera);
        } else {
            if (this.getById(opera.getId()) == null) {
                throw new BusinessException("剧目不存在");
            }
            this.updateById(opera);
        }
        knowledgeBase.invalidate();
        return opera;
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = {CacheConfig.CACHE_HOT_OPERAS, CacheConfig.CACHE_OPERAS_BY_CATEGORY}, allEntries = true)
    public void deleteByAdmin(Long id) {
        if (id == null || this.getById(id) == null) {
            throw new BusinessException("剧目不存在");
        }
        this.removeById(id);
        knowledgeBase.invalidate();
    }
}
