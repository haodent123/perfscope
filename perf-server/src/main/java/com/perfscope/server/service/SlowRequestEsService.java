package com.perfscope.server.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.Time;
import co.elastic.clients.elasticsearch.core.IndexRequest;
import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.indices.CreateIndexRequest;
import co.elastic.clients.elasticsearch.indices.ExistsRequest;
import com.perfscope.server.entity.SlowRequestLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class SlowRequestEsService {

    private static final Logger log = LoggerFactory.getLogger(SlowRequestEsService.class);
    private static final String INDEX_NAME = "perfscope-slow-requests";
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'");

    private final ElasticsearchClient esClient;

    public SlowRequestEsService(ElasticsearchClient esClient) {
        this.esClient = esClient;
    }

    public void ensureIndex() {
        try {
            boolean exists = esClient.indices().exists(ExistsRequest.of(e -> e.index(INDEX_NAME))).value();
            if (!exists) {
                esClient.indices().create(CreateIndexRequest.of(c -> c
                    .index(INDEX_NAME)
                    .settings(s -> s
                        .numberOfShards("1")
                        .numberOfReplicas("0")
                        .refreshInterval(Time.of(t -> t.time("5s")))
                    )
                    .mappings(m -> m
                        .properties("traceId", p -> p.keyword(k -> k))
                        .properties("projectId", p -> p.keyword(k -> k))
                        .properties("interfacePath", p -> p.keyword(k -> k))
                        .properties("httpMethod", p -> p.keyword(k -> k))
                        .properties("statusCode", p -> p.integer(i -> i))
                        .properties("durationMs", p -> p.long_(l -> l))
                        .properties("thresholdMs", p -> p.long_(l -> l))
                        .properties("requestParams", p -> p.text(t -> t))
                        .properties("stackTrace", p -> p.text(t -> t))
                        .properties("clientIp", p -> p.keyword(k -> k))
                        .properties("agentVersion", p -> p.keyword(k -> k))
                        .properties("createdAt", p -> p.date(d -> d.format("strict_date_optional_time")))
                    )
                ));
                log.info("[ES] Created index {}", INDEX_NAME);
            }
        } catch (IOException e) {
            log.error("[ES] Failed to ensure index {}", INDEX_NAME, e);
        }
    }

    public void index(SlowRequestLog logEntity) {
        try {
            Map<String, Object> doc = new java.util.HashMap<>();
            doc.put("traceId", logEntity.getTraceId());
            doc.put("projectId", logEntity.getProjectId());
            doc.put("interfacePath", logEntity.getInterfacePath());
            doc.put("httpMethod", logEntity.getHttpMethod());
            doc.put("statusCode", logEntity.getStatusCode());
            doc.put("durationMs", logEntity.getDurationMs());
            doc.put("thresholdMs", logEntity.getThresholdMs());
            doc.put("requestParams", logEntity.getRequestParams() != null ? logEntity.getRequestParams() : "");
            doc.put("stackTrace", logEntity.getStackTrace() != null ? logEntity.getStackTrace() : "");
            doc.put("clientIp", logEntity.getClientIp() != null ? logEntity.getClientIp() : "");
            doc.put("agentVersion", logEntity.getAgentVersion() != null ? logEntity.getAgentVersion() : "");
            doc.put("createdAt", logEntity.getCreatedAt() != null
                ? logEntity.getCreatedAt().format(DT_FMT)
                : java.time.LocalDateTime.now().format(DT_FMT));

            esClient.index(IndexRequest.of(i -> i
                .index(INDEX_NAME)
                .id(logEntity.getTraceId())
                .document(doc)
            ));
        } catch (IOException e) {
            log.error("[ES] Failed to index slow request {}", logEntity.getTraceId(), e);
        }
    }

    public List<SlowRequestLog> searchByInterface(String projectId, String interfacePath, int size) {
        List<SlowRequestLog> results = new ArrayList<>();
        try {
            SearchResponse<Map> response = esClient.search(SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .query(q -> q.bool(b -> b
                    .must(m -> m.term(t -> t.field("projectId").value(projectId)))
                    .must(m -> m.term(t -> t.field("interfacePath").value(interfacePath)))
                ))
                .sort(so -> so.field(f -> f.field("createdAt").order(co.elastic.clients.elasticsearch._types.SortOrder.Desc)))
                .size(size)
            ), Map.class);

            for (Hit<Map> hit : response.hits().hits()) {
                results.add(mapToEntity(hit.source()));
            }
        } catch (IOException e) {
            log.error("[ES] Search failed", e);
        }
        return results;
    }

    public List<SlowRequestLog> searchByTraceId(String traceId) {
        List<SlowRequestLog> results = new ArrayList<>();
        try {
            SearchResponse<Map> response = esClient.search(SearchRequest.of(s -> s
                .index(INDEX_NAME)
                .query(q -> q.term(t -> t.field("traceId").value(traceId)))
                .size(1)
            ), Map.class);

            for (Hit<Map> hit : response.hits().hits()) {
                results.add(mapToEntity(hit.source()));
            }
        } catch (IOException e) {
            log.error("[ES] Search by traceId failed", e);
        }
        return results;
    }

    @SuppressWarnings("unchecked")
    private SlowRequestLog mapToEntity(Map<String, Object> source) {
        if (source == null) return null;
        SlowRequestLog log = new SlowRequestLog();
        log.setTraceId((String) source.get("traceId"));
        log.setProjectId((String) source.get("projectId"));
        log.setInterfacePath((String) source.get("interfacePath"));
        log.setHttpMethod((String) source.get("httpMethod"));
        log.setStatusCode(source.get("statusCode") instanceof Number
            ? ((Number) source.get("statusCode")).intValue() : 200);
        log.setDurationMs(source.get("durationMs") instanceof Number
            ? ((Number) source.get("durationMs")).longValue() : 0L);
        log.setThresholdMs(source.get("thresholdMs") instanceof Number
            ? ((Number) source.get("thresholdMs")).longValue() : 1000L);
        log.setRequestParams((String) source.get("requestParams"));
        log.setStackTrace((String) source.get("stackTrace"));
        log.setClientIp((String) source.get("clientIp"));
        log.setAgentVersion((String) source.get("agentVersion"));
        return log;
    }
}
