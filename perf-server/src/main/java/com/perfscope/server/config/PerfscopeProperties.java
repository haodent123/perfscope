package com.perfscope.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "perfscope")
public class PerfscopeProperties {

    private ConsumerProperties consumer = new ConsumerProperties();
    private StorageProperties storage = new StorageProperties();

    public ConsumerProperties getConsumer() {
        return consumer;
    }

    public void setConsumer(ConsumerProperties consumer) {
        this.consumer = consumer;
    }

    public StorageProperties getStorage() {
        return storage;
    }

    public void setStorage(StorageProperties storage) {
        this.storage = storage;
    }

    public static class ConsumerProperties {
        private String topics = "perf.requests.v1,perf.slow-requests.v1";

        public String getTopics() {
            return topics;
        }

        public void setTopics(String topics) {
            this.topics = topics;
        }
    }

    public static class StorageProperties {
        private boolean mysqlEnabled = true;
        private boolean esEnabled = false;
        private int minuteRetentionDays = 30;
        private int hourlyRetentionDays = 90;

        public boolean isMysqlEnabled() {
            return mysqlEnabled;
        }

        public void setMysqlEnabled(boolean mysqlEnabled) {
            this.mysqlEnabled = mysqlEnabled;
        }

        public boolean isEsEnabled() {
            return esEnabled;
        }

        public void setEsEnabled(boolean esEnabled) {
            this.esEnabled = esEnabled;
        }

        public int getMinuteRetentionDays() {
            return minuteRetentionDays;
        }

        public void setMinuteRetentionDays(int minuteRetentionDays) {
            this.minuteRetentionDays = minuteRetentionDays;
        }

        public int getHourlyRetentionDays() {
            return hourlyRetentionDays;
        }

        public void setHourlyRetentionDays(int hourlyRetentionDays) {
            this.hourlyRetentionDays = hourlyRetentionDays;
        }
    }
}
