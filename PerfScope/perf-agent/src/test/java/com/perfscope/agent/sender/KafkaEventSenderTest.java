package com.perfscope.agent.sender;

import com.perfscope.agent.buffer.EventBuffer;
import com.perfscope.common.model.AgentConfig;
import com.perfscope.common.model.PerformanceEvent;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.*;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class KafkaEventSenderTest {

    private static final String BOOTSTRAP = "localhost:9092";
    private static final String TOPIC_REQUESTS = "perf.requests.v1";
    private static final String TOPIC_SLOW = "perf.slow-requests.v1";

    private AgentConfig config;
    private EventBuffer buffer;
    private KafkaEventSender sender;

    @BeforeAll
    static void setUpAll() {
        Properties props = new Properties();
        props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        props.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
        try (AdminClient admin = AdminClient.create(props)) {
            admin.listTopics().names().get(3, TimeUnit.SECONDS);
            // Ensure topics exist
            admin.createTopics(Collections.singletonList(new NewTopic(TOPIC_REQUESTS, 1, (short) 1)));
            admin.createTopics(Collections.singletonList(new NewTopic(TOPIC_SLOW, 1, (short) 1)));
        } catch (Exception e) {
            Assumptions.assumeTrue(false, "Kafka not available at " + BOOTSTRAP + ": " + e.getMessage());
        }
    }

    @BeforeEach
    void setUp() {
        config = new AgentConfig();
        config.setTransportType("kafka");
        config.setKafkaBootstrapServers(BOOTSTRAP);
        config.setTopicRequests(TOPIC_REQUESTS);
        config.setTopicSlow(TOPIC_SLOW);
        config.setKafkaAcks("1");
        config.setFlushIntervalMs(500);
        config.setBatchSize(10);
        config.setSpillEnabled(false);
        buffer = new EventBuffer(config);
        sender = new KafkaEventSender(config, buffer);
    }

    @AfterEach
    void tearDown() {
        if (sender != null) {
            sender.shutdown();
        }
    }

    @Test
    void testSendEvents() throws Exception {
        sender.start();

        PerformanceEvent event = new PerformanceEvent();
        event.setTraceId(UUID.randomUUID().toString());
        event.setProjectId("test-project");
        event.setInterfacePath("GET /api/hello");
        event.setHttpMethod("GET");
        event.setStatusCode(200);
        event.setDurationMs(50);
        event.setThresholdMs(1000);

        buffer.offer(event);

        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-consumer-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(Collections.singletonList(TOPIC_REQUESTS));
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(10));
            assertFalse(records.isEmpty(), "Should receive at least one message");
            assertTrue(records.iterator().next().value().contains("test-project"));
        }
    }

    @Test
    void testSlowRequestRoutedToSlowTopic() throws Exception {
        sender.start();

        PerformanceEvent event = new PerformanceEvent();
        event.setTraceId(UUID.randomUUID().toString());
        event.setProjectId("test-project");
        event.setInterfacePath("GET /api/slow");
        event.setHttpMethod("GET");
        event.setStatusCode(200);
        event.setDurationMs(1500);
        event.setThresholdMs(1000);

        buffer.offer(event);

        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, BOOTSTRAP);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-consumer-" + UUID.randomUUID());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
            consumer.subscribe(Collections.singletonList(TOPIC_SLOW));
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(10));
            assertFalse(records.isEmpty(), "Slow request should go to slow topic");
            assertTrue(records.iterator().next().value().contains("test-project"));
        }
    }
}
