package com.furuan.toutiao.mapper;

import com.furuan.toutiao.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户管理专用查询：与用户模块的 UserMapper 共用同一张 user 表，
 * 但分页筛选 SQL 独立放在这里，避免改动注册/登录相关代码
 */
@Mapper
public interface UserAdminMapper {

    /**
     * 用户管理分页查询，支持账号模糊匹配、角色、状态筛选，按 ID 倒序
     */
    @Select("""
            <script>
            SELECT id, username, nickname, phone, email, role, status, create_time, update_time
            FROM `user`
            <where>
                <if test="username != null and username != ''">
                    AND username LIKE CONCAT('%', #{username}, '%')
                </if>
                <if test="role != null and role != ''">
                    AND role = #{role}
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
            </where>
            ORDER BY id DESC
            LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<User> selectAdminPage(@Param("username") String username,
                               @Param("role") String role,
                               @Param("status") String status,
                               @Param("offset") long offset,
                               @Param("pageSize") int pageSize);

    /**
     * 统计数量，筛选条件与分页查询保持一致
     */
    @Select("""
            <script>
            SELECT COUNT(1)
            FROM `user`
            <where>
                <if test="username != null and username != ''">
                    AND username LIKE CONCAT('%', #{username}, '%')
                </if>
                <if test="role != null and role != ''">
                    AND role = #{role}
                </if>
                <if test="status != null and status != ''">
                    AND status = #{status}
                </if>
            </where>
            </script>
            """)
    long countAdminList(@Param("username") String username,
                        @Param("role") String role,
                        @Param("status") String status);
}
