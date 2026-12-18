package com.furuan.toutiao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.furuan.toutiao.dto.AdminCommentRow;
import com.furuan.toutiao.dto.CommentMineRow;
import com.furuan.toutiao.dto.CommentQueryRow;
import com.furuan.toutiao.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 统计某新闻下全部正常评论数（含一级评论与回复），用于发表评论后返回可见评论数
     */
    @Select("SELECT COUNT(1) FROM `comment` WHERE news_id = #{newsId} AND status = 'NORMAL'")
    long countNormalByNewsId(@Param("newsId") Long newsId);

    /**
     * 统计某新闻下一级评论总数；评论列表按一级评论分页
     */
    @Select("""
            SELECT COUNT(1)
            FROM `comment` c
            JOIN news n ON n.id = c.news_id
            WHERE c.news_id = #{newsId}
              AND c.parent_id = 0
              AND c.status = 'NORMAL'
              AND n.status = 'PUBLISHED'
              AND n.publish_time <= #{now}
            """)
    long countFirstLevel(@Param("newsId") Long newsId, @Param("now") LocalDateTime now);

    /**
     * 分页查询一级评论：只返回 NORMAL 评论，且所属新闻必须前台可见（PUBLISHED 且已到发布时间）
     * 昵称通过 LEFT JOIN user 表取得
     */
    @Select("""
            SELECT c.id AS comment_id,
                   c.parent_id,
                   c.content,
                   c.user_id,
                   u.nickname,
                   c.create_time
            FROM `comment` c
            JOIN news n ON n.id = c.news_id
            LEFT JOIN `user` u ON u.id = c.user_id
            WHERE c.news_id = #{newsId}
              AND c.parent_id = 0
              AND c.status = 'NORMAL'
              AND n.status = 'PUBLISHED'
              AND n.publish_time <= #{now}
            ORDER BY c.create_time DESC, c.id DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<CommentQueryRow> selectFirstLevelPage(@Param("newsId") Long newsId,
                                               @Param("now") LocalDateTime now,
                                               @Param("offset") long offset,
                                               @Param("pageSize") int pageSize);

    /**
     * 批量查询一级评论下的回复，按时间正序展示
     */
    @Select("""
            <script>
            SELECT c.id AS comment_id,
                   c.parent_id,
                   c.content,
                   c.user_id,
                   u.nickname,
                   c.create_time
            FROM `comment` c
            LEFT JOIN `user` u ON u.id = c.user_id
            WHERE c.status = 'NORMAL'
              AND c.parent_id IN
              <foreach collection="parentIds" item="pid" open="(" separator="," close=")">
                  #{pid}
              </foreach>
            ORDER BY c.create_time ASC, c.id ASC
            </script>
            """)
    List<CommentQueryRow> selectReplies(@Param("parentIds") List<Long> parentIds);

    /**
     * 后台评论分页：查全部状态，可按新闻、用户、状态筛选
     */
    @Select("""
            <script>
            SELECT c.id AS comment_id,
                   c.news_id,
                   c.user_id,
                   u.nickname,
                   c.content,
                   c.status,
                   c.create_time
            FROM `comment` c
            LEFT JOIN `user` u ON u.id = c.user_id
            WHERE 1 = 1
            <if test="newsId != null">
                AND c.news_id = #{newsId}
            </if>
            <if test="userId != null">
                AND c.user_id = #{userId}
            </if>
            <if test="status != null">
                AND c.status = #{status}
            </if>
            ORDER BY c.create_time DESC, c.id DESC
            LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<AdminCommentRow> selectAdminPage(@Param("newsId") Long newsId,
                                          @Param("userId") Long userId,
                                          @Param("status") String status,
                                          @Param("offset") long offset,
                                          @Param("pageSize") int pageSize);

    /**
     * 后台评论总数：筛选条件与 selectAdminPage 保持一致
     */
    @Select("""
            <script>
            SELECT COUNT(1) FROM `comment` c
            WHERE 1 = 1
            <if test="newsId != null">
                AND c.news_id = #{newsId}
            </if>
            <if test="userId != null">
                AND c.user_id = #{userId}
            </if>
            <if test="status != null">
                AND c.status = #{status}
            </if>
            </script>
            """)
    long countAdminList(@Param("newsId") Long newsId,
                        @Param("userId") Long userId,
                        @Param("status") String status);

    /**
     * 逻辑删除/屏蔽：只把 NORMAL 改为 DELETED，返回 0 表示评论已不是 NORMAL
     */
    @Update("UPDATE `comment` SET status = 'DELETED', update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = 'NORMAL'")
    int softDelete(@Param("id") Long id, @Param("updateTime") LocalDateTime updateTime);

    /**
     * 逻辑删除某条一级评论下的全部正常回复
     */
    @Update("UPDATE `comment` SET status = 'DELETED', update_time = #{updateTime} "
            + "WHERE parent_id = #{parentId} AND status = 'NORMAL'")
    int softDeleteReplies(@Param("parentId") Long parentId, @Param("updateTime") LocalDateTime updateTime);

    /**
     * 我的评论分页：只查本人正常评论，关联新闻标题与栏目名称
     */
    @Select("""
            SELECT c.id AS comment_id,
                   c.news_id,
                   n.title AS news_title,
                   n.category_id,
                   cat.name AS category_name,
                   c.parent_id,
                   c.content,
                   c.status,
                   c.create_time
            FROM `comment` c
            LEFT JOIN news n ON n.id = c.news_id
            LEFT JOIN category cat ON cat.id = n.category_id
            WHERE c.user_id = #{userId}
              AND c.status = 'NORMAL'
            ORDER BY c.create_time DESC, c.id DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<CommentMineRow> selectMinePage(@Param("userId") Long userId,
                                        @Param("offset") long offset,
                                        @Param("pageSize") int pageSize);

    /**
     * 我的评论总数：条件与 selectMinePage 保持一致
     */
    @Select("SELECT COUNT(1) FROM `comment` c WHERE c.user_id = #{userId} AND c.status = 'NORMAL'")
    long countMine(@Param("userId") Long userId);
}
