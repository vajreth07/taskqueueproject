package com.nurix.taskqueue.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
public class AppConfig {
    private Worker worker = new Worker();
    private Ratelimit ratelimit = new Ratelimit();

    public Worker getWorker() {
        return worker;
    }

    public void setWorker(Worker worker) {
        this.worker = worker;
    }

    public Ratelimit getRatelimit() {
        return ratelimit;
    }

    public void setRatelimit(Ratelimit ratelimit) {
        this.ratelimit = ratelimit;
    }

    public static class Worker {
        private long pollingRate = 2000;
        private int threadPoolSize = 5;

        public long getPollingRate() {
            return pollingRate;
        }

        public void setPollingRate(long pollingRate) {
            this.pollingRate = pollingRate;
        }

        public int getThreadPoolSize() {
            return threadPoolSize;
        }

        public void setThreadPoolSize(int threadPoolSize) {
            this.threadPoolSize = threadPoolSize;
        }
    }

    public static class Ratelimit {
        private int maxRequests = 10;

        public int getMaxRequests() {
            return maxRequests;
        }

        public void setMaxRequests(int maxRequests) {
            this.maxRequests = maxRequests;
        }
    }
}
