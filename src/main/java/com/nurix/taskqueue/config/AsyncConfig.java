package com.nurix.taskqueue.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

@Configuration
@EnableAsync
public class AsyncConfig {

    private final AppConfig appConfig;

    public AsyncConfig(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    @Bean
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(appConfig.getWorker().getThreadPoolSize());
        scheduler.setThreadNamePrefix("worker-");
        scheduler.setWaitForTasksToCompleteOnShutdown(true);
        scheduler.setAwaitTerminationSeconds(60);
        return scheduler;
    }

    @Bean(name = "taskExecutor")
    public org.springframework.core.task.TaskExecutor taskExecutor() {
        org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor executor = new org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor();
        executor.setCorePoolSize(appConfig.getWorker().getThreadPoolSize());
        executor.setMaxPoolSize(appConfig.getWorker().getThreadPoolSize());
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("job-exec-");
        executor.initialize();
        return executor;
    }
}
