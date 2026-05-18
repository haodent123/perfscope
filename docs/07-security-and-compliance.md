# 07 — 安全与权限体系细化方案

> 模块: Security & Compliance  
> 对应总方案: [第五章 安全设计](../性能监控平台设计方案-v2.1.md#五安全设计)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [认证体系](#2-认证体系)
3. [权限控制 (RBAC)](#3-权限控制-rbac)
4. [数据安全](#4-数据安全)
5. [API 安全](#5-api-安全)
6. [审计日志](#6-审计日志)
7. [合规要求](#7-合规要求)
8. [配置说明](#8-配置说明)
9. [实现要点](#9-实现要点)
10. [验收标准](#10-验收标准)
11. [附录](#11-附录)

---

## 1. 概述

### 1.1 模块职责

安全与权限体系是 Perfscope 平台的**安全基座**，负责：

1. **身份认证**: 用户登录、Token 管理、Session 控制
2. **访问控制**: 基于角色的权限管理（RBAC）
3. **数据安全**: 敏感数据脱敏、加密存储、传输安全
4. **API 安全**: 限流、防刷、参数校验、CORS
5. **审计追踪**: 所有敏感操作记录审计日志
6. **合规保障**: 满足 GDPR、个人信息保护法等法规要求

### 1.2 安全目标

| 目标 | 指标 |
|------|------|
| 认证安全 | JWT 签名不可伪造，Token 过期自动失效 |
| 权限控制 | 越权访问请求 100% 拦截 |
| 数据泄露 | 敏感字段零明文暴露 |
| 审计覆盖 | 敏感操作 100% 记录 |
| 合规通过 | 通过安全评审和合规审计 |

### 1.3 安全架构总览

```
┌─────────────────────────────────────────────────────────────┐
│                      安全防线分层                             │
├─────────────────────────────────────────────────────────────┤
│ Layer 1: 网络层                                              │
│  ├─ HTTPS/TLS 1.3 加密传输                                  │
│  ├─ WAF 防护 (SQL 注入、XSS)                                │
│  └─ DDoS 防护                                               │
├─────────────────────────────────────────────────────────────┤
│ Layer 2: 网关层                                              │
│  ├─ API 限流 (漏桶/令牌桶)                                  │
│  ├─ IP 黑白名单                                             │
│  └─ CORS 控制                                               │
├─────────────────────────────────────────────────────────────┤
│ Layer 3: 应用层                                              │
│  ├─ JWT 认证                                                │
│  ├─ RBAC 鉴权                                               │
│  ├─ 参数校验                                                │
│  └─ 敏感数据脱敏                                            │
├─────────────────────────────────────────────────────────────┤
│ Layer 4: 数据层                                              │
│  ├─ 字段级加密 (AES-256-GCM)                                │
│  ├─ 密钥托管 (KMS)                                          │
│  └─ 数据库访问控制                                          │
├─────────────────────────────────────────────────────────────┤
│ Layer 5: 审计层                                              │
│  ├─ 操作审计日志                                            │
│  ├─ 访问日志                                                │
│  └─ 日志保留 365 天                                         │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. 认证体系

### 2.1 JWT Token 设计

```
Token 类型:
  ├─ access_token:  有效期 2h，用于 API 鉴权
  └─ refresh_token: 有效期 7d，用于刷新 access_token

Token 结构 (JWT):
  Header:
    { "alg": "RS256", "typ": "JWT" }
  
  Payload:
    {
      "sub": "user_id_123",        // 用户ID
      "name": "张三",
      "email": "zhangsan@company.com",
      "role": "developer",          // admin | developer | viewer
      "projects": ["order-service", "pay-service"],  // 可访问项目
      "iat": 1715923200,            // 签发时间
      "exp": 1715930400,            // 过期时间 (2h)
      "jti": "unique-token-id"      // Token 唯一标识 (用于吊销)
    }
  
  Signature: RS256 私钥签名

密钥管理:
  - 私钥: 存储在 K8s Secret / HashiCorp Vault
  - 公钥: 分发到各服务用于验签
  - 轮换周期: 90 天
```

### 2.2 认证流程

```
用户登录
  │
  ├─ POST /auth/login
  │   Body: { "username": "...", "password": "..." }
  │
  ├─ 1. 验证用户名密码 (LDAP / 数据库)
  ├─ 2. 查询用户角色和权限
  ├─ 3. 生成 access_token + refresh_token
  ├─ 4. 将 Token 元数据存入 Redis (用于吊销)
  │
  └─ 返回: { access_token, refresh_token, expires_in }

API 请求
  │
  ├─ Header: Authorization: Bearer {access_token}
  │
  ├─ 1. 提取 Token
  ├─ 2. 验签 (RS256 公钥)
  ├─ 3. 检查过期时间
  ├─ 4. 检查 Token 是否被吊销 (Redis 黑名单)
  ├─ 5. 解析角色和项目权限
  └─ 6. 注入 SecurityContext

Token 刷新
  │
  ├─ POST /auth/refresh
  │   Body: { "refresh_token": "..." }
  │
  ├─ 1. 验证 refresh_token
  ├─ 2. 检查 refresh_token 未被吊销
  ├─ 3. 生成新的 access_token + refresh_token
  ├─ 4. 吊销旧的 refresh_token (轮换)
  └─ 返回新的 Token 对
```

### 2.3 Token 吊销

```java
@Component
public class TokenBlacklistService {
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    private static final String BLACKLIST_PREFIX = "perf:token:blacklist:";
    
    /**
     * 吊销 Token (用户登出、权限变更、安全事件)
     */
    public void revokeToken(String jti, long expireSeconds) {
        redisTemplate.opsForValue().set(
            BLACKLIST_PREFIX + jti, 
            "1", 
            expireSeconds, 
            TimeUnit.SECONDS
        );
    }
    
    /**
     * 检查 Token 是否被吊销
     */
    public boolean isRevoked(String jti) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + jti));
    }
    
    /**
     * 用户登出时吊销其所有 Token
     */
    public void revokeAllUserTokens(String userId) {
        // 标记用户所有 Token 失效
        redisTemplate.opsForValue().set(
            "perf:user:revoke:" + userId,
            String.valueOf(System.currentTimeMillis()),
            7, TimeUnit.DAYS
        );
    }
}
```

---

## 3. 权限控制 (RBAC)

### 3.1 角色模型

```
┌─────────────────────────────────────────────────────────────┐
│                        角色体系                              │
├─────────────────────────────────────────────────────────────┤
│                                                             │
│  ┌─────────┐    ┌───────────┐    ┌─────────────────────┐   │
│  │  admin  │    │ developer │    │       viewer        │   │
│  │  管理员  │    │  开发者    │    │       观察者         │   │
│  └────┬────┘    └─────┬─────┘    └──────────┬──────────┘   │
│       │               │                     │              │
│       ▼               ▼                     ▼              │
│  ┌──────────────────────────────────────────────────────┐  │
│  │ 权限矩阵:                                              │  │
│  │                                                        │  │
│  │ 功能                  admin  developer  viewer        │  │
│  │ ─────────────────────────────────────────────────    │  │
│  │ 看板查看               ✅       ✅        ✅         │  │
│  │ 接口分析               ✅       ✅        ✅         │  │
│  │ 调用链详情             ✅       ✅        ❌         │  │
│  │ 堆栈查看               ✅       ✅        ❌         │  │
│  │ AI 分析                ✅       ✅        ❌         │  │
│  │ 阈值配置               ✅       ❌        ❌         │  │
│  │ 告警规则配置           ✅       ❌        ❌         │  │
│  │ 项目配置               ✅       ❌        ❌         │  │
│  │ 数据导出               ✅       ✅        ❌         │  │
│  │ 用户管理               ✅       ❌        ❌         │  │
│  │ 审计日志查看           ✅       ❌        ❌         │  │
│  └──────────────────────────────────────────────────────┘  │
│                                                             │
│  项目隔离:                                                   │
│  - admin: 可访问所有项目                                     │
│  - developer: 只能访问被授权的项目 (JWT projects 字段)       │
│  - viewer: 只能访问被授权的项目，且只读                       │
└─────────────────────────────────────────────────────────────┘
```

### 3.2 权限注解实现

```java
// 自定义权限注解
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {
    String[] value();  // "admin", "developer", "viewer"
}

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireProject {
    String param() default "project_id";  // 从请求参数中提取项目ID
}

// AOP 切面实现
@Aspect
@Component
public class AuthorizationAspect {
    
    @Around("@annotation(requireRole)")
    public Object checkRole(ProceedingJoinPoint point, RequireRole requireRole) throws Throwable {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String userRole = auth.getRole();
        
        if (!Arrays.asList(requireRole.value()).contains(userRole)) {
            throw new AccessDeniedException("权限不足");
        }
        
        return point.proceed();
    }
    
    @Around("@annotation(requireProject)")
    public Object checkProject(ProceedingJoinPoint point, RequireProject requireProject) throws Throwable {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String userRole = auth.getRole();
        
        // admin 不检查项目权限
        if ("admin".equals(userRole)) {
            return point.proceed();
        }
        
        // 提取请求中的 project_id
        String projectId = extractProjectId(point, requireProject.param());
        List<String> allowedProjects = auth.getProjects();
        
        if (!allowedProjects.contains(projectId)) {
            throw new AccessDeniedException("无该项目访问权限");
        }
        
        return point.proceed();
    }
}

// 使用示例
@RestController
public class ConfigController {
    
    @PutMapping("/config/thresholds/{id}")
    @RequireRole("admin")  // 只有 admin 可修改阈值
    public Result updateThreshold(@PathVariable Long id, @RequestBody ThresholdRequest req) {
        // ...
    }
    
    @GetMapping("/interfaces")
    @RequireRole({"admin", "developer", "viewer"})
    @RequireProject  // 检查项目权限
    public Result listInterfaces(@RequestParam String project_id) {
        // ...
    }
}
```

### 3.3 数据权限过滤

```java
@Component
public class DataPermissionFilter {
    
    /**
     * 为查询添加项目权限过滤
     */
    public <T> void filterByProject(Wrapper<T> wrapper, String projectIdColumn) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if ("admin".equals(auth.getRole())) {
            return;  // admin 不过滤
        }
        
        List<String> allowedProjects = auth.getProjects();
        wrapper.in(projectIdColumn, allowedProjects);
    }
}
```

---

## 4. 数据安全

### 4.1 敏感数据识别与脱敏

```java
@Component
public class DataMaskingService {
    
    // 脱敏规则
    private static final Map<String, MaskRule> MASK_RULES = Map.of(
        "phone", new MaskRule("(\\d{3})\\d{4}(\\d{4})", "$1****$2"),
        "id_card", new MaskRule("(\\d{4})\\d{10}(\\d{4})", "$1**********$2"),
        "email", new MaskRule("(\\w{2})\\w+(@\\w+)", "$1***$2"),
        "bank_card", new MaskRule("(\\d{4})\\d{8,12}(\\d{4})", "$1 **** **** $2")
    );
    
    /**
     * 对 JSON 对象中的敏感字段脱敏
     */
    public String maskJson(String json) {
        JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
        
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            String key = entry.getKey().toLowerCase();
            MaskRule rule = findRule(key);
            
            if (rule != null && entry.getValue().isJsonPrimitive()) {
                String value = entry.getValue().getAsString();
                obj.addProperty(entry.getKey(), rule.apply(value));
            }
        }
        
        return obj.toString();
    }
    
    /**
     * 密码/密钥类字段整值替换
     */
    public String maskSecret(String json) {
        JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
        
        for (String secretKey : List.of("password", "passwd", "secret", "token", "apiKey", "api_key")) {
            if (obj.has(secretKey)) {
                obj.addProperty(secretKey, "***REDACTED***");
            }
        }
        
        return obj.toString();
    }
}
```

### 4.2 字段级加密

```java
@Component
public class FieldEncryptionService {
    
    @Autowired
    private KmsClient kmsClient;
    
    private static final String ENCRYPTION_ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_TAG_LENGTH = 128;
    private static final int IV_LENGTH = 12;
    
    /**
     * 加密字段
     */
    public String encrypt(String plaintext) {
        try {
            // 从 KMS 获取数据密钥
            DataKey dataKey = kmsClient.generateDataKey();
            
            // 生成 IV
            byte[] iv = new byte[IV_LENGTH];
            SecureRandom.getInstanceStrong().nextBytes(iv);
            
            // AES-GCM 加密
            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, dataKey.getPlaintextKey(), gcmSpec);
            
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            
            // 格式: base64(iv + ciphertext) + ":" + encrypted_data_key
            String encryptedData = Base64.getEncoder().encodeToString(iv) + "." 
                + Base64.getEncoder().encodeToString(ciphertext);
            
            return encryptedData + ":" + dataKey.getEncryptedKey();
            
        } catch (Exception e) {
            throw new EncryptionException("加密失败", e);
        }
    }
    
    /**
     * 解密字段
     */
    public String decrypt(String encryptedValue) {
        try {
            String[] parts = encryptedValue.split(":");
            String encryptedData = parts[0];
            String encryptedDataKey = parts[1];
            
            // 从 KMS 解密数据密钥
            SecretKey dataKey = kmsClient.decryptDataKey(encryptedDataKey);
            
            // 解析 IV 和密文
            String[] dataParts = encryptedData.split("\\.");
            byte[] iv = Base64.getDecoder().decode(dataParts[0]);
            byte[] ciphertext = Base64.getDecoder().decode(dataParts[1]);
            
            // AES-GCM 解密
            Cipher cipher = Cipher.getInstance(ENCRYPTION_ALGORITHM);
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, dataKey, gcmSpec);
            
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
            
        } catch (Exception e) {
            throw new EncryptionException("解密失败", e);
        }
    }
}
```

### 4.3 传输安全

```yaml
# Nginx SSL 配置
server {
    listen 443 ssl http2;
    server_name perfscope.internal;
    
    ssl_certificate /etc/nginx/ssl/perfscope.crt;
    ssl_certificate_key /etc/nginx/ssl/perfscope.key;
    ssl_protocols TLSv1.3;
    ssl_ciphers 'TLS_AES_256_GCM_SHA384:TLS_CHACHA20_POLY1305_SHA256';
    ssl_prefer_server_ciphers on;
    
    # HSTS
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
    
    # 安全响应头
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-Frame-Options "DENY" always;
    add_header X-XSS-Protection "1; mode=block" always;
    add_header Referrer-Policy "strict-origin-when-cross-origin" always;
}

# Kafka SASL/SSL
security.protocol=SASL_SSL
sasl.mechanism=SCRAM-SHA-512
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required \
    username="perfscope" password="${KAFKA_PASSWORD}";
ssl.truststore.location=/etc/kafka/truststore.jks
ssl.truststore.password=${TRUSTSTORE_PASSWORD}
```

---

## 5. API 安全

### 5.1 限流实现

```java
@Component
public class RateLimitInterceptor implements HandlerInterceptor {
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, 
                             Object handler) throws Exception {
        
        // 提取用户标识
        String userId = extractUserId(request);
        String path = request.getRequestURI();
        
        // 令牌桶算法
        RateLimitConfig config = getRateLimitConfig(path);
        if (config == null) return true;
        
        String key = String.format("perf:ratelimit:%s:%s", userId, path);
        
        // Lua 脚本实现令牌桶
        String lua = """
            local key = KEYS[1]
            local rate = tonumber(ARGV[1])      -- 每秒产生令牌数
            local capacity = tonumber(ARGV[2])   -- 桶容量
            local now = tonumber(ARGV[3])        -- 当前时间戳(毫秒)
            local requested = tonumber(ARGV[4])  -- 请求令牌数
            
            local last_tokens = redis.call('hget', key, 'tokens')
            local last_updated = redis.call('hget', key, 'updated')
            
            if last_tokens == false then
                last_tokens = capacity
                last_updated = 0
            else
                last_tokens = tonumber(last_tokens)
                last_updated = tonumber(last_updated)
            end
            
            local elapsed = math.max(0, now - last_updated)
            local new_tokens = math.min(capacity, last_tokens + elapsed * rate / 1000)
            
            local allowed = new_tokens >= requested
            local remaining_tokens = new_tokens
            
            if allowed then
                remaining_tokens = new_tokens - requested
            end
            
            redis.call('hset', key, 'tokens', remaining_tokens)
            redis.call('hset', key, 'updated', now)
            redis.call('expire', key, 60)
            
            return {allowed and 1 or 0, math.floor(remaining_tokens)}
            """;
        
        Long[] result = redisTemplate.execute(
            new DefaultRedisScript<>(lua, Long[].class),
            Collections.singletonList(key),
            String.valueOf(config.getRatePerSecond()),
            String.valueOf(config.getBurst()),
            String.valueOf(System.currentTimeMillis()),
            "1"
        );
        
        if (result == null || result[0] == 0) {
            response.setStatus(429);
            response.getWriter().write("{\"code\":429,\"error\":\"RATE_LIMITED\",\"message\":\"请求过于频繁\"}");
            return false;
        }
        
        // 设置剩余配额响应头
        response.setHeader("X-RateLimit-Remaining", String.valueOf(result[1]));
        return true;
    }
}
```

### 5.2 限流配置

```yaml
rate-limit:
  # 看板查询
  /dashboard/**:
    qps: 2          # 每秒 2 次
    burst: 20       # 突发 20 次
  
  # Trace 详情
  /traces/**:
    qps: 1
    burst: 10
  
  # LLM 分析
  /analysis/async:
    qps: 0.1        # 每 10 秒 1 次
    burst: 2
  
  # 导出
  /export/**:
    qps: 0.05       # 每 20 秒 1 次
    burst: 1
  
  # 登录
  /auth/login:
    qps: 0.2        # 每 5 秒 1 次
    burst: 5
```

### 5.3 参数校验

```java
public class InterfaceListRequest {
    
    @NotBlank(message = "project_id 不能为空")
    @Size(max = 32, message = "project_id 长度不能超过 32")
    private String projectId;
    
    @Size(max = 256, message = "搜索关键字长度不能超过 256")
    private String search;
    
    @Min(value = 1, message = "page 最小为 1")
    private int page = 1;
    
    @Min(value = 1, message = "size 最小为 1")
    @Max(value = 100, message = "size 最大为 100")
    private int size = 20;
    
    @Pattern(regexp = "duration|count|slow_rate", message = "无效的排序字段")
    private String sort = "slow_rate";
    
    @Pattern(regexp = "asc|desc", message = "排序方式必须是 asc 或 desc")
    private String order = "desc";
}
```

---

## 6. 审计日志

### 6.1 审计范围

| 操作类型 | 具体动作 | 记录内容 |
|---------|---------|---------|
| 看板访问 | VIEW_DASHBOARD | 项目、时间范围 |
| 接口查看 | VIEW_INTERFACE | 接口路径 |
| 调用链查看 | VIEW_TRACE | trace_id |
| 导出数据 | EXPORT_DATA | 导出范围、格式、文件大小 |
| AI 分析 | RUN_ANALYSIS | 接口、模型、token 消耗 |
| 配置修改 | UPDATE_CONFIG | 修改前/后值 |
| 告警确认 | ACK_ALERT | alert_id |
| 用户登录 | USER_LOGIN | IP、设备、结果 |

### 6.2 审计实现

```java
@Aspect
@Component
public class AuditLogAspect {
    
    @Autowired
    private AuditLogMapper auditLogMapper;
    
    @Around("@annotation(audit)")
    public Object around(ProceedingJoinPoint point, Audit audit) throws Throwable {
        long startTime = System.currentTimeMillis();
        
        try {
            Object result = point.proceed();
            
            // 记录成功
            saveAuditLog(audit, point, result, null, System.currentTimeMillis() - startTime);
            
            return result;
        } catch (Exception e) {
            // 记录失败
            saveAuditLog(audit, point, null, e.getMessage(), System.currentTimeMillis() - startTime);
            throw e;
        }
    }
    
    private void saveAuditLog(Audit audit, ProceedingJoinPoint point, 
                               Object result, String error, long durationMs) {
        AuditLog log = new AuditLog();
        log.setUserId(getCurrentUserId());
        log.setAction(audit.action());
        log.setTargetType(audit.targetType());
        log.setTargetId(extractTargetId(point, audit.targetParam()));
        log.setDetail(JSON.toJSONString(Map.of(
            "args", maskSensitiveArgs(point.getArgs()),
            "result", maskSensitiveResult(result),
            "error", error,
            "duration_ms", durationMs
        )));
        log.setClientIp(getClientIp());
        log.setCreatedAt(LocalDateTime.now());
        
        auditLogMapper.insert(log);
    }
}

// 使用示例
@RestController
public class TraceController {
    
    @GetMapping("/traces/{traceId}")
    @Audit(action = "VIEW_TRACE", targetType = "TRACE", targetParam = "traceId")
    public Result getTraceDetail(@PathVariable String traceId) {
        // ...
    }
}
```

---

## 7. 合规要求

### 7.1 GDPR / 个人信息保护法

| 要求 | 实现方案 |
|------|---------|
| 数据最小化 | 只采集必要的性能数据，request_params 默认脱敏 |
| 目的限制 | 数据仅用于性能监控，不作其他用途 |
| 存储期限 | 明细 90 天，聚合 365 天，到期自动删除 |
| 访问控制 | RBAC + 项目隔离，防止未授权访问 |
| 数据可携带 | 支持导出个人相关数据 |
| 删除权 | 提供数据删除 API |

### 7.2 代码隐私合规

```yaml
llm:
  compliance:
    # 高密级项目强制使用本地模型
    high_security_projects:
      - "payment-service"
      - "user-auth-service"
    
    # 外部 LLM 隐私设置
    external_llm:
      do_not_train: true      # 要求提供商不用于训练
      data_retention_days: 0  # 不要求保留
    
    # 本地模型 (满足完全离线要求)
    local_model:
      endpoint: http://ollama.internal:11434
      model: qwen3:32b
```

---

## 8. 配置说明

```yaml
security:
  # JWT 配置
  jwt:
    algorithm: RS256
    access-token-expiration: 7200      # 2h
    refresh-token-expiration: 604800   # 7d
    key-rotation-days: 90
    issuer: "perfscope"
    audience: "perfscope-api"
  
  # CORS
  cors:
    allowed-origins: "https://perfscope.internal"
    allowed-methods: "GET,POST,PUT,DELETE,OPTIONS"
    allowed-headers: "Authorization,Content-Type,X-Request-ID"
    allow-credentials: true
    max-age: 3600
  
  # 加密
  encryption:
    kms:
      provider: aws-kms  # aws-kms / aliyun-kms / vault
      key-id: ${KMS_KEY_ID}
      region: ap-southeast-1
    fields:
      - table: slow_request_log
        column: request_params
        algorithm: AES-256-GCM
  
  # 脱敏
  masking:
    enabled: true
    rules:
      - pattern: "phone"
        regex: "(\\d{3})\\d{4}(\\d{4})"
        replacement: "$1****$2"
      - pattern: "id_card"
        regex: "(\\d{4})\\d{10}(\\d{4})"
        replacement: "$1**********$2"
  
  # 审计
  audit:
    enabled: true
    async: true        # 异步写入
    queue-size: 10000
    retention-days: 365
  
  # 密钥扫描
  secret-scan:
    enabled: true
    patterns:
      - name: "AWS Access Key"
        regex: "AKIA[0-9A-Z]{16}"
      - name: "GitHub Token"
        regex: "gh[pousr]_[A-Za-z0-9_]{36,}"
```

---

## 9. 实现要点

### 9.1 安全加固清单

| 检查项 | 状态 | 说明 |
|--------|------|------|
| HTTPS 强制跳转 | ✅ | HSTS + 301 跳转 |
| JWT 签名算法 | ✅ | RS256，非对称加密 |
| Token 过期时间 | ✅ | access 2h, refresh 7d |
| Token 吊销 | ✅ | Redis 黑名单 |
| 密码存储 | ✅ | bcrypt 哈希 |
| SQL 注入防护 | ✅ | MyBatis 参数化查询 |
| XSS 防护 | ✅ | 输出转义 + CSP |
| CSRF 防护 | ✅ | JWT 天然免疫 |
| 敏感数据加密 | ✅ | AES-256-GCM + KMS |
| 密钥轮换 | ✅ | 90 天自动轮换 |

### 9.2 密钥管理

```
密钥生命周期:
  生成 → 分发 → 使用 → 轮换 → 销毁

KMS 集成:
  1. 应用启动时从 KMS 获取数据密钥
  2. 数据密钥缓存在内存中 (不持久化)
  3. 数据密钥过期后重新获取
  4. 主密钥轮换由 KMS 自动处理

K8s Secret:
  apiVersion: v1
  kind: Secret
  metadata:
    name: perfscope-secrets
  type: Opaque
  stringData:
    DB_PASSWORD: "${DB_PASSWORD}"
    JWT_PRIVATE_KEY: "${JWT_PRIVATE_KEY}"
    KMS_KEY_ID: "${KMS_KEY_ID}"
```

---

## 10. 验收标准

### 10.1 功能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| SEC-001 | JWT 认证 | Token 正确签发和验签 |
| SEC-002 | Token 过期 | 过期 Token 返回 401 |
| SEC-003 | Token 吊销 | 吊销后 Token 立即失效 |
| SEC-004 | 角色权限 | admin/developer/viewer 权限正确 |
| SEC-005 | 项目隔离 | 用户只能访问授权项目 |
| SEC-006 | 数据脱敏 | 手机号/身份证等正确脱敏 |
| SEC-007 | 字段加密 | 敏感字段 AES 加密存储 |
| SEC-008 | 限流 | 超限返回 429 |
| SEC-009 | 审计日志 | 敏感操作全部记录 |
| SEC-010 | HTTPS | 所有 API 强制 HTTPS |
| SEC-011 | 密钥扫描 | 源码中密钥被检测并替换 |
| SEC-012 | 本地模型 | 高密级项目强制走本地模型 |

### 10.2 安全测试

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| PENTEST-001 | SQL 注入 | 渗透测试通过 |
| PENTEST-002 | XSS | 渗透测试通过 |
| PENTEST-003 | 越权访问 | 所有越权请求被拦截 |
| PENTEST-004 | 敏感数据泄露 | 无敏感字段明文暴露 |

---

## 11. 附录

### 11.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 2.1 JWT 设计 | 5.2 | 补充完整 Token 结构 |
| 3.1 角色模型 | 5.2 | 细化权限矩阵 |
| 3.2 权限注解 | — | 新增 AOP 实现 |
| 4.1 脱敏 | 5.1 | 补充具体规则 |
| 4.2 字段加密 | 5.1 | 新增 AES-GCM 实现 |
| 5.1 限流 | — | 新增令牌桶实现 |
| 6.0 审计日志 | 5.3 | 补充 AOP 实现 |
| 7.0 合规 | — | 新增 GDPR / 个保法 |
| 9.2 密钥管理 | — | 新增 |

### 11.2 相关文档

- [04 — API 服务与看板细化方案](04-api-and-dashboard.md)
- [06 — LLM 分析引擎细化方案](06-llm-analysis-engine.md)
- [08 — 部署与运维手册](08-deployment-and-operations.md)
