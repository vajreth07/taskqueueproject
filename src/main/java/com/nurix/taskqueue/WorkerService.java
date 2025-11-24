package com.nurix.taskqueue;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Optional;
import java.util.Random;

@Service
public class WorkerService {
    private static final Logger log = LoggerFactory.getLogger(WorkerService.class);
    private final JobRepository jobRepository;
    private final JobProcessor jobProcessor;

    public WorkerService(JobRepository jobRepository, JobProcessor jobProcessor) {
        this.jobRepository = jobRepository;
        this.jobProcessor = jobProcessor;
    }

    @Scheduled(fixedDelayString = "${app.worker.polling-rate}")
    @Transactional
    public void processJob() {
        // Poll for a job
        Optional<Job> jobOpt = jobRepository.findNextJobToProcess();
        if (jobOpt.isPresent()) {
            Job job = jobOpt.get();
            log.info("Polled job: {}", job.getId());

            // Mark as leased immediately to prevent other threads/instances from picking it
            // up
            // Note: In a real system, we'd want a more robust lease mechanism (e.g.
            // status=LEASED or a timestamp)
            // For now, setting to RUNNING is fine as long as we do it synchronously here.
            // However, since processing is async, if we don't change status here, the next
            // poll might pick it up.
            // But wait, findNextJobToProcess uses PESSIMISTIC_WRITE lock.
            // If we return from this method, the transaction commits.
            // So we MUST change the state here before returning, otherwise the next poll
            // will see it as PENDING.

            job.setStatus(JobStatus.RUNNING);
            jobRepository.save(job);

            // Hand off to async processor
            jobProcessor.process(job);
        }
    }
}
