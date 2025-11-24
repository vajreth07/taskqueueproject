package com.nurix.taskqueue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class RecoveryService implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(RecoveryService.class);
    private final JobRepository jobRepository;

    public RecoveryService(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        log.info("Checking for stuck RUNNING jobs...");
        // In a real system, we might check for lease expiration.
        // For this prototype, we assume any RUNNING job at startup was interrupted by a
        // crash.
        List<Job> stuckJobs = jobRepository.findByStatus(JobStatus.RUNNING);
        if (!stuckJobs.isEmpty()) {
            log.info("Found {} stuck jobs. Resetting to PENDING.", stuckJobs.size());
            for (Job job : stuckJobs) {
                job.setStatus(JobStatus.PENDING);
                jobRepository.save(job);
                log.info("Recovered job: {}", job.getId());
            }
        } else {
            log.info("No stuck jobs found.");
        }
    }
}
