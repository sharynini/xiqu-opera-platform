package com.xiqu.xiquplatform.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.xiqu.xiquplatform.entity.Opera;

import java.util.List;

/**
 * 剧目服务接口
 */
public interface OperaService extends IService<Opera> {

    /**
     * 分页获取剧目列表
     *
     * @param page    页码
     * @param size    每页数量
     * @param category 剧种（可选）
     * @param keyword  搜索关键词（可选）
     * @return 分页后的剧目列表
     */
    Page<Opera> getOperaPage(Integer page, Integer size, String category, String keyword);

    /**
     * 根据ID获取剧目详情
     *
     * @param id 剧目ID
     * @return 剧目详情
     */
    Opera getOperaDetail(Long id);

    /**
     * 根据剧种获取剧目列表
     *
     * @param category 剧种
     * @return 剧目列表
     */
    List<Opera> getOperasByCategory(String category);

    /**
     * 获取热门剧目
     */
    List<Opera> getHotOperas(Integer limit);

    /**
     * 获取相关剧目
     */
    List<Opera> getRelatedOperas(Long operaId, Integer limit);

    /**
     * 同剧种推荐
     */
    List<Opera> getRecommendByCategory(String category, Long excludeId, Integer limit);

    /**
     * 管理后台：新增或更新剧目（会清除相关缓存）
     *
     * @param opera 剧目（id 为空则新增）
     * @return 保存后的剧目
     */
    Opera saveByAdmin(Opera opera);

    /**
     * 管理后台：删除剧目（会清除相关缓存）
     *
     * @param id 剧目ID
     */
    void deleteByAdmin(Long id);
}
