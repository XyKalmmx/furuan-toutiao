package com.furuan.toutiao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.furuan.toutiao.dto.NewsMineRow;
import com.furuan.toutiao.entity.News;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface NewsMapper extends BaseMapper<News> {

    /**
     * 提交审核：仅 DRAFT、REJECTED 允许流转到 PENDING，其余状态条件不满足
     */
    @Update("UPDATE news SET status = 'PENDING', update_time = #{updateTime} "
            + "WHERE id = #{id} AND status IN ('DRAFT', 'REJECTED')")
    int submitForReview(@Param("id") Long id, @Param("updateTime") LocalDateTime updateTime);

    /**
     * 审核：仅 PENDING 可流转；通过只写 APPROVED 或 REJECTED，绝不写 publish_time
     */
    @Update("UPDATE news SET status = #{targetStatus}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status = 'PENDING'")
    int audit(@Param("id") Long id,
              @Param("targetStatus") String targetStatus,
              @Param("updateTime") LocalDateTime updateTime);

    /**
     * 发布：仅 APPROVED 允许流转到 PUBLISHED，并写入 publish_time
     */
    @Update("UPDATE news SET status = 'PUBLISHED', publish_time = #{publishTime}, update_time = #{publishTime} "
            + "WHERE id = #{id} AND status = 'APPROVED'")
    int publish(@Param("id") Long id, @Param("publishTime") LocalDateTime publishTime);

    /**
     * 下架：仅 PUBLISHED、SCHEDULED 允许流转
     */
    @Update("UPDATE news SET status = #{targetStatus}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND status IN ('PUBLISHED', 'SCHEDULED')")
    int offline(@Param("id") Long id,
                @Param("targetStatus") String targetStatus,
                @Param("updateTime") LocalDateTime updateTime);

    /**
     * 前台新闻列表：SQL 强制附加 status = 'PUBLISHED'，只返回发布已到时的新闻；
     * keyword 对标题、摘要、正文做模糊匹配；同时统计阅读量与可见评论数
     */
    @Select("""
            <script>
            SELECT n.id, n.title, n.summary, n.cover_url, n.category_id, n.author, n.status,
                   n.publish_time, n.view_count, n.create_time, n.update_time,
                   (SELECT COUNT(1) FROM `comment` c
                     WHERE c.news_id = n.id AND c.status = 'NORMAL') AS comment_count
            FROM news n
            WHERE n.status = 'PUBLISHED' AND n.publish_time &lt;= #{now}
            <if test="categoryId != null">
                AND n.category_id = #{categoryId}
            </if>
            <if test="keyword != null">
                AND (n.title LIKE CONCAT('%', #{keyword}, '%')
                     OR n.summary LIKE CONCAT('%', #{keyword}, '%')
                     OR n.content LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <choose>
                <when test='"publishTime_asc".equals(sort)'>
                    ORDER BY n.publish_time ASC, n.id ASC
                </when>
                <when test='"viewCount_desc".equals(sort)'>
                    ORDER BY n.view_count DESC, n.publish_time DESC, n.id DESC
                </when>
                <otherwise>
                    ORDER BY n.publish_time DESC, n.id DESC
                </otherwise>
            </choose>
            LIMIT #{offset}, #{size}
            </script>
            """)
    List<News> selectPublishedPage(@Param("categoryId") Long categoryId,
                                   @Param("keyword") String keyword,
                                   @Param("sort") String sort,
                                   @Param("now") LocalDateTime now,
                                   @Param("offset") long offset,
                                   @Param("size") int size);

    /**
     * 前台新闻列表总数：条件与列表查询保持一致
     */
    @Select("""
            <script>
            SELECT COUNT(1) FROM news n
            WHERE n.status = 'PUBLISHED' AND n.publish_time &lt;= #{now}
            <if test="categoryId != null">
                AND n.category_id = #{categoryId}
            </if>
            <if test="keyword != null">
                AND (n.title LIKE CONCAT('%', #{keyword}, '%')
                     OR n.summary LIKE CONCAT('%', #{keyword}, '%')
                     OR n.content LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            </script>
            """)
    long countPublished(@Param("categoryId") Long categoryId,
                        @Param("keyword") String keyword,
                        @Param("now") LocalDateTime now);

    /**
     * 前台新闻详情：SQL 强制附加 status = 'PUBLISHED' 且发布时间已到，即使传入 id 也不会返回未发布内容
     */
    @Select("SELECT n.id, n.title, n.summary, n.content, n.cover_url, n.category_id, n.author, n.status, "
            + "n.publish_time, n.view_count, n.create_time, n.update_time, "
            + "(SELECT COUNT(1) FROM `comment` c WHERE c.news_id = n.id AND c.status = 'NORMAL') AS comment_count "
            + "FROM news n WHERE n.id = #{id} AND n.status = 'PUBLISHED' AND n.publish_time <= #{now} LIMIT 1")
    News selectPublishedById(@Param("id") Long id, @Param("now") LocalDateTime now);

    /**
     * B 端按状态分页查询：传了合法 status 时按该状态过滤，不再强制 PUBLISHED，
     * 也不限制 publish_time（B 端需要看到未发布稿件）。
     */
    @Select("""
            <script>
            SELECT n.id, n.title, n.summary, n.cover_url, n.category_id, n.author, n.status,
                   n.publish_time, n.view_count, n.create_time, n.update_time,
                   (SELECT COUNT(1) FROM `comment` c
                     WHERE c.news_id = n.id AND c.status = 'NORMAL') AS comment_count
            FROM news n
            WHERE n.status = #{status}
            <if test="categoryId != null">
                AND n.category_id = #{categoryId}
            </if>
            <if test="keyword != null">
                AND (n.title LIKE CONCAT('%', #{keyword}, '%')
                     OR n.summary LIKE CONCAT('%', #{keyword}, '%')
                     OR n.content LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <choose>
                <when test='"publishTime_asc".equals(sort)'>
                    ORDER BY COALESCE(n.publish_time, n.update_time) ASC, n.id ASC
                </when>
                <when test='"viewCount_desc".equals(sort)'>
                    ORDER BY n.view_count DESC, COALESCE(n.publish_time, n.update_time) DESC, n.id DESC
                </when>
                <otherwise>
                    ORDER BY COALESCE(n.publish_time, n.update_time) DESC, n.id DESC
                </otherwise>
            </choose>
            LIMIT #{offset}, #{size}
            </script>
            """)
    List<News> selectByStatusPage(@Param("categoryId") Long categoryId,
                                  @Param("keyword") String keyword,
                                  @Param("status") String status,
                                  @Param("sort") String sort,
                                  @Param("offset") long offset,
                                  @Param("size") int size);

    /**
     * B 端按状态统计总数：条件与 selectByStatusPage 保持一致
     */
    @Select("""
            <script>
            SELECT COUNT(1) FROM news n
            WHERE n.status = #{status}
            <if test="categoryId != null">
                AND n.category_id = #{categoryId}
            </if>
            <if test="keyword != null">
                AND (n.title LIKE CONCAT('%', #{keyword}, '%')
                     OR n.summary LIKE CONCAT('%', #{keyword}, '%')
                     OR n.content LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            </script>
            """)
    long countByStatus(@Param("categoryId") Long categoryId,
                       @Param("keyword") String keyword,
                       @Param("status") String status);

    /**
     * 阅读量原子累加：仅对已发布且已到发布时间的新闻生效；显式 set update_time = update_time，
     * 避免 ON UPDATE CURRENT_TIMESTAMP 把“更新时间”也改成阅读时间。
     */
    @Update("UPDATE news SET view_count = view_count + 1, update_time = update_time "
            + "WHERE id = #{id} AND status = 'PUBLISHED' AND publish_time <= #{now}")
    int incrementViewCount(@Param("id") Long id, @Param("now") LocalDateTime now);

    /**
     * 我的投稿分页：只查本人（submitter_id）稿件，支持状态筛选。
     * submit_time 取 update_time（实际表无独立提交时间字段）；
     * reject_reason 取最近一条 REJECTED 审核意见。
     */
    @Select("""
            <script>
            SELECT n.id AS news_id,
                   n.title,
                   n.status,
                   n.update_time AS submit_time,
                   (SELECT a.opinion FROM audit_record a
                     WHERE a.news_id = n.id AND a.result = 'REJECTED'
                     ORDER BY a.id DESC LIMIT 1) AS reject_reason,
                   n.create_time
            FROM news n
            WHERE n.submitter_id = #{userId}
            <if test="status != null">
                AND n.status = #{status}
            </if>
            ORDER BY n.update_time DESC, n.id DESC
            LIMIT #{offset}, #{size}
            </script>
            """)
    List<NewsMineRow> selectMinePage(@Param("userId") Long userId,
                                     @Param("status") String status,
                                     @Param("offset") long offset,
                                     @Param("size") int size);

    /**
     * 我的投稿总数：条件与 selectMinePage 保持一致
     */
    @Select("""
            <script>
            SELECT COUNT(1) FROM news n
            WHERE n.submitter_id = #{userId}
            <if test="status != null">
                AND n.status = #{status}
            </if>
            </script>
            """)
    long countMine(@Param("userId") Long userId, @Param("status") String status);

    /**
     * 审核留痕：只增不改，供“我的投稿”展示驳回原因
     */
    @Insert("INSERT INTO audit_record (news_id, auditor_id, result, opinion, status, create_time, update_time) "
            + "VALUES (#{newsId}, #{auditorId}, #{result}, #{opinion}, 'VALID', #{now}, #{now})")
    int insertAuditRecord(@Param("newsId") Long newsId,
                          @Param("auditorId") Long auditorId,
                          @Param("result") String result,
                          @Param("opinion") String opinion,
                          @Param("now") LocalDateTime now);
}
