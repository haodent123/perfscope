package com.perfscope.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.perfscope.server.entity.SysUser;
import com.perfscope.server.mapper.SysUserMapper;
import com.perfscope.server.model.ApiResponse;
import com.perfscope.server.security.JwtTokenProvider;
import com.perfscope.server.service.RedisService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserMapper sysUserMapper;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;
    private final RedisService redisService;

    public AuthController(SysUserMapper sysUserMapper,
                          JwtTokenProvider jwtTokenProvider,
                          PasswordEncoder passwordEncoder,
                          RedisService redisService) {
        this.sysUserMapper = sysUserMapper;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.redisService = redisService;
    }

    @PostMapping("/login")
    public ApiResponse<Map<String, String>> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");

        // Brute-force protection
        String failKey = "perfscope:auth:fail:" + username;
        String failCountStr = redisService.get(failKey) != null ? redisService.get(failKey).toString() : "0";
        int failCount = Integer.parseInt(failCountStr);
        if (failCount >= 5) {
            return ApiResponse.error(429, "Account locked due to too many failed attempts. Try again later.");
        }

        SysUser user = sysUserMapper.selectOne(
                new QueryWrapper<SysUser>().eq("username", username));
        if (user == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
            redisService.set(failKey, String.valueOf(failCount + 1), 900); // 15 min lockout window
            return ApiResponse.error(401, "Invalid username or password");
        }

        redisService.delete(failKey);
        if (user.getEnabled() != null && user.getEnabled() == 0) {
            return ApiResponse.error(403, "Account disabled");
        }

        List<String> roles = sysUserMapper.selectRoleCodesByUserId(user.getId());
        String role = roles.isEmpty() ? "viewer" : roles.get(0);

        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), role);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        return ApiResponse.success(Map.of(
                "accessToken", accessToken,
                "refreshToken", refreshToken,
                "role", role
        ));
    }

    @PostMapping("/refresh")
    public ApiResponse<Map<String, String>> refresh(@RequestHeader("X-Refresh-Token") String refreshToken) {
        if (!jwtTokenProvider.validateToken(refreshToken)) {
            return ApiResponse.error(401, "Invalid refresh token");
        }
        Long userId = jwtTokenProvider.getUserId(refreshToken);
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            return ApiResponse.error(401, "User not found");
        }

        List<String> roles = sysUserMapper.selectRoleCodesByUserId(user.getId());
        String role = roles.isEmpty() ? "viewer" : roles.get(0);

        String newAccessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), role);
        return ApiResponse.success(Map.of("accessToken", newAccessToken));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader("Authorization") String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            // Add token to blacklist with its remaining TTL
            try {
                var claims = jwtTokenProvider.parseToken(token);
                long exp = claims.getExpiration().getTime();
                long now = System.currentTimeMillis();
                long ttl = Math.max(0, (exp - now) / 1000);
                if (ttl > 0) {
                    redisService.sAdd("perfscope:jwt:blacklist", token);
                    long currentTtl = redisService.getTTL("perfscope:jwt:blacklist");
                    long newTtl = Math.max(currentTtl, ttl);
                    redisService.expire("perfscope:jwt:blacklist", newTtl);
                }
            } catch (Exception ignored) {
            }
        }
        return ApiResponse.success(null);
    }
}
