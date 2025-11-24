package com.nurix.taskqueue;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.nurix.taskqueue.config.AppConfig;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(AppConfig.class)
public class TaskQueueApplication {

	public static void main(String[] args) {
		SpringApplication.run(TaskQueueApplication.class, args);
	}

}
