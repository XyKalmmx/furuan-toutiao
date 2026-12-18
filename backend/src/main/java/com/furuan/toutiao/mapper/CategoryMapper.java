package com.furuan.toutiao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.furuan.toutiao.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface CategoryMapper extends BaseMapper<Category> {

    /**
     * 统计栏目下全部状态的新闻数量（含草稿、待审核、已驳回、定时、已发布、已撤下），
     * 用于栏目删除前的保护校验
     */
    @Select("SELECT COUNT(1) FROM news WHERE category_id = #{categoryId}")
    long countNewsByCategoryId(@Param("categoryId") Long categoryId);
}
