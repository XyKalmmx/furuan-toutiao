package com.furuan.toutiao.config;

import com.furuan.toutiao.common.BusinessException;
import com.furuan.toutiao.dto.LoginUser;
import com.furuan.toutiao.entity.User;
import com.furuan.toutiao.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 签发与解析工具，载荷包含 userId、username、role
 */
@Component
public class JwtUtil {

    private final SecretKey key;
    private final long expireSeconds;
    private final UserMapper userMapper;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expire-seconds}") long expireSeconds,
                   UserMapper userMapper) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireSeconds;
        this.userMapper = userMapper;
    }

    public String createToken(Long userId, String username, String role) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(now)
                .expiration(new Date(now.getTime() + expireSeconds * 1000))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    /**
     * 解析原始 Token，取出 userId、username、role
     * Token 缺失、签名错误、格式错误或已过期统一抛 401，不暴露具体校验细节
     */
    public LoginUser parseToken(String token) {
        if (token == null || token.isBlank()) {
            throw new BusinessException(401, "请先登录");
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            Object userIdClaim = claims.get("userId");
            if (userIdClaim == null) {
                throw new BusinessException(401, "请先登录");
            }
            Long userId = userIdClaim instanceof Number
                    ? ((Number) userIdClaim).longValue()
                    : Long.valueOf(String.valueOf(userIdClaim));
            String role = claims.get("role", String.class);
            if (role == null || role.isBlank()) {
                throw new BusinessException(401, "请先登录");
            }

            // JWT 本身无状态，Token 签发后无法感知账号是否被停用；
            // 因此验签通过后再回查 user.status，非 ENABLED 一律按未登录处理，
            // 避免停用账号拿着旧 Token 继续写入数据。
            User user = userMapper.selectById(userId);
            if (user == null || user.getStatus() == null
                    || !"ENABLED".equalsIgnoreCase(user.getStatus())) {
                // 统一提示“请先登录”，不暴露账号被停用等具体原因，避免账号枚举
                throw new BusinessException(401, "请先登录");
            }

            // 角色以数据库当前值为准：管理员调整角色后旧 Token 不能继续沿用旧权限
            String currentRole = user.getRole() == null || user.getRole().isBlank()
                    ? role : user.getRole();
            String currentUsername = user.getUsername() == null || user.getUsername().isBlank()
                    ? claims.getSubject() : user.getUsername();
            return new LoginUser(userId, currentUsername, currentRole);
        } catch (BusinessException e) {
            throw e;
        } catch (JwtException | IllegalArgumentException e) {
            // 过期、签名不合法、结构错误都在这里转换为未认证
            throw new BusinessException(401, "请先登录");
        }
    }

    /**
     * 解析请求头 Authorization（Bearer 格式），取出当前登录用户
     */
    public LoginUser parseAuthorization(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new BusinessException(401, "请先登录");
        }
        return parseToken(authorization.substring("Bearer ".length()).trim());
    }

    /**
     * 可选解析：用于公开接口识别当前登录用户（如详情页阅读去重）。
     * 未携带 Token、Token 无效或账号不可用时返回 null，不抛异常，不影响游客访问。
     */
    public LoginUser parseOptionalAuthorization(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        try {
            return parseToken(authorization.substring("Bearer ".length()).trim());
        } catch (BusinessException e) {
            return null;
        }
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
