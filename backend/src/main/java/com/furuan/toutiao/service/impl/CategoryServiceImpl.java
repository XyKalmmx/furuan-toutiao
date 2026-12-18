package com.furuan.toutiao.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.config.JwtUtil;
import com.furuan.toutiao.dto.CategoryAddRequest;
import com.furuan.toutiao.dto.CategoryUpdateRequest;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.entity.Category;
import com.furuan.toutiao.mapper.CategoryMapper;
import com.furuan.toutiao.service.CategoryService;
import com.furuan.toutiao.vo.CategoryDeleteVO;
import com.furuan.toutiao.vo.CategoryListVO;
import com.furuan.toutiao.vo.CategoryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final DateTimeFormatter ISO_OFFSET = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private static final String ROLE_ADMIN = "ADMIN";

    private static final Set<String> CATEGORY_STATUSES = Set.of(
            Category.STATUS_ENABLED, Category.STATUS_DISABLED);

    private final CategoryMapper categoryMapper;
    private final JwtUtil jwtUtil;

    @Override
    public CategoryListVO list(boolean includeDisabled, String authorization) {
        // 含隐藏栏目的查询仅管理员可用；默认前台只返回 ENABLED
        if (includeDisabled) {
            LoginUser user = jwtUtil.parseAuthorization(authorization);
            if (!ROLE_ADMIN.equals(user.getRole())) {
                throw new BusinessException(403, "仅管理员可查看隐藏栏目");
            }
        }

        LambdaQueryWrapper<Category> wrapper = new LambdaQueryWrapper<>();
        if (!includeDisabled) {
            wrapper.eq(Category::getStatus, Category.STATUS_ENABLED);
        }
        wrapper.orderByAsc(Category::getSortNo).orderByAsc(Category::getId);

        List<Category> categories = categoryMapper.selectList(wrapper);
        List<CategoryVO> list = new ArrayList<>(categories.size());
        for (Category category : categories) {
            list.add(toVO(category));
        }
        return new CategoryListVO(list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryVO add(CategoryAddRequest request, String authorization) {
        requireAdmin(authorization);

        String name = request.getName() == null ? "" : request.getName().trim();
        if (name.length() < 2 || name.length() > 50) {
            throw new BusinessException(400, "栏目名称需为 2–50 字");
        }
        int sortNo = request.getSortNo() == null ? 0 : request.getSortNo();
        if (sortNo < 0) {
            throw new BusinessException(400, "排序值不能小于 0");
        }
        String status = request.getStatus() == null ? Category.STATUS_ENABLED : request.getStatus().trim();
        if (!CATEGORY_STATUSES.contains(status)) {
            throw new BusinessException(400, "栏目状态只能为 ENABLED 或 DISABLED");
        }

        LocalDateTime now = LocalDateTime.now();
        Category category = new Category();
        category.setName(name);
        category.setSortNo(sortNo);
        category.setStatus(status);
        category.setCreateTime(now);
        category.setUpdateTime(now);
        categoryMapper.insert(category);

        return new CategoryVO(category.getId(), category.getName(), category.getSortNo(),
                category.getStatus(), format(now), format(now));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryVO update(Long categoryId, CategoryUpdateRequest request, String authorization) {
        requireAdmin(authorization);

        Category existing = categoryMapper.selectById(categoryId);
        if (existing == null) {
            throw new BusinessException(404, "栏目不存在");
        }

        // 至少提交一个可修改字段
        if (request.getName() == null && request.getSortNo() == null && request.getStatus() == null) {
            throw new BusinessException(400, "请至少提供一个需要修改的字段");
        }

        Category update = new Category();
        update.setId(categoryId);

        if (request.getName() != null) {
            String name = request.getName().trim();
            if (name.length() < 2 || name.length() > 50) {
                throw new BusinessException(400, "栏目名称需为 2–50 字");
            }
            update.setName(name);
        }
        if (request.getSortNo() != null) {
            if (request.getSortNo() < 0) {
                throw new BusinessException(400, "排序值不能小于 0");
            }
            update.setSortNo(request.getSortNo());
        }
        if (request.getStatus() != null) {
            String status = request.getStatus().trim();
            if (!CATEGORY_STATUSES.contains(status)) {
                throw new BusinessException(400, "栏目状态只能为 ENABLED 或 DISABLED");
            }
            update.setStatus(status);
        }

        LocalDateTime now = LocalDateTime.now();
        update.setUpdateTime(now);
        categoryMapper.updateById(update);

        Category result = categoryMapper.selectById(categoryId);
        return toVO(result);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CategoryDeleteVO delete(Long categoryId, String authorization) {
        requireAdmin(authorization);

        Category existing = categoryMapper.selectById(categoryId);
        if (existing == null) {
            throw new BusinessException(404, "栏目不存在");
        }

        // 删除保护：统计该栏目下全部状态的新闻数量，>0 时拒绝并返回具体数量
        long newsCount = categoryMapper.countNewsByCategoryId(categoryId);
        if (newsCount > 0) {
            throw new BusinessException(409, "栏目下还有 " + newsCount + " 篇新闻，无法删除");
        }

        categoryMapper.deleteById(categoryId);
        return new CategoryDeleteVO(categoryId, true);
    }

    /**
     * 栏目写操作仅管理员可调用
     */
    private LoginUser requireAdmin(String authorization) {
        LoginUser user = jwtUtil.parseAuthorization(authorization);
        if (!ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException(403, "仅管理员可管理栏目");
        }
        return user;
    }

    private CategoryVO toVO(Category category) {
        return new CategoryVO(
                category.getId(),
                category.getName(),
                category.getSortNo(),
                category.getStatus(),
                format(category.getCreateTime()),
                format(category.getUpdateTime()));
    }

    private String format(LocalDateTime time) {
        return time == null ? null : time.atZone(ZONE).format(ISO_OFFSET);
    }
}
