package com.perfscope.server.llm;

import org.springframework.stereotype.Component;

@Component
public class MockLlmProvider implements LlmProvider {

    @Override
    public String getName() {
        return "mock";
    }

    @Override
    public LlmResponse chat(String systemPrompt, String userPrompt) {
        String mockJson = """
            {
              "bottleneck": "数据库查询缺少索引，导致全表扫描",
              "confidence": 85,
              "suggestions": [
                {
                  "type": "sql_optimization",
                  "priority": "high",
                  "description": "为 order_id 字段添加索引",
                  "code": "CREATE INDEX idx_order_id ON orders(order_id);"
                },
                {
                  "type": "caching",
                  "priority": "medium",
                  "description": "使用 Redis 缓存热点数据",
                  "code": "@Cacheable(value = 'order', key = '#id')"
                },
                {
                  "type": "async",
                  "priority": "low",
                  "description": "将非核心逻辑异步化",
                  "code": "@Async\\npublic CompletableFuture<Void> sendNotify(Order order) { ... }"
                }
              ]
            }
            """;
        return LlmResponse.success(mockJson, 1200, 0.02);
    }

    @Override
    public boolean isAvailable() {
        return true;
    }
}
