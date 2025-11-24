package com.nurix.taskqueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import java.util.Random;

@Service
public class JobProcessor {
    private static final Logger log = LoggerFactory.getLogger(JobProcessor.class);
    private final JobRepository jobRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final Random random = new Random();

    public JobProcessor(JobRepository jobRepository, SimpMessagingTemplate messagingTemplate) {
        this.jobRepository = jobRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Async("taskExecutor")
    public void process(Job job) {
        log.info("Processing job asynchronously: {}", job.getId());

        job.setStatus(JobStatus.RUNNING);
        jobRepository.save(job);
        broadcastUpdate(job);

        try {
            if ("FAIL_TEST".equals(job.getType())) {
                Thread.sleep(1000); // Delay to make RUNNING state visible
                throw new RuntimeException("Simulated failure for UI testing");
            }
            Thread.sleep(random.nextInt(5000) + 2000); // Simulate work (2-7 seconds)
            job.setStatus(JobStatus.COMPLETED);
            job.setResult("Processed successfully");
        } catch (Exception e) {
            log.error("Job failed", e);
            if (job.getRetries() < 3) {
                job.setRetries(job.getRetries() + 1);
                job.setStatus(JobStatus.PENDING); // Retry
            } else {
                job.setStatus(JobStatus.FAILED); // DLQ
                job.setResult("Failed after 3 retries: " + e.getMessage());
                log.error("Job moved to DLQ: {}", job.getId());
            }
        }

        jobRepository.save(job);
        broadcastUpdate(job);
        log.info("Job finished: {} with status {}", job.getId(), job.getStatus());
    }

    private void broadcastUpdate(Job job) {
        messagingTemplate.convertAndSend("/topic/jobs", job);
        messagingTemplate.convertAndSend("/topic/stats", "refresh");
    }
}
