package com.nurix.taskqueue;

import org.springframework.web.bind.annotation.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import com.nurix.taskqueue.dto.JobRequest;
import com.nurix.taskqueue.dto.JobResponse;
import jakarta.validation.Valid;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@SuppressWarnings("null")
public class JobController {
    private final JobRepository jobRepository;
    private final RateLimiterService rateLimiterService;
    private final SimpMessagingTemplate messagingTemplate; // Added field

    public JobController(JobRepository jobRepository, RateLimiterService rateLimiterService,
            SimpMessagingTemplate messagingTemplate) { // Modified constructor
        this.jobRepository = jobRepository;
        this.rateLimiterService = rateLimiterService;
        this.messagingTemplate = messagingTemplate; // Initialized new field
    }

    /**
     * Submits a new job to the queue.
     * Enforces rate limiting and concurrent job limits.
     *
     * @param request The job request DTO
     * @param userId  The ID of the user submitting the job (from header)
     * @return The created job response
     */
    @PostMapping("/jobs")
    public JobResponse submitJob(@Valid @RequestBody JobRequest request,
            @RequestHeader(value = "X-User-ID", defaultValue = "anonymous") String userId) {
        if (!rateLimiterService.tryAcquire(userId)) {
            throw new RuntimeException("Rate limit exceeded");
        }

        long concurrentJobs = jobRepository.countByUserIdAndStatusIn(userId,
                List.of(JobStatus.PENDING, JobStatus.RUNNING));
        if (concurrentJobs >= 5) {
            throw new RuntimeException("Concurrent job limit exceeded (max 5)");
        }

        Job job = new Job();
        job.setType(request.getType());
        job.setPayload(request.getPayload());
        job.setIdempotencyKey(request.getIdempotencyKey());

        if (job.getIdempotencyKey() != null && !job.getIdempotencyKey().isEmpty()) {
            return jobRepository.findByIdempotencyKey(job.getIdempotencyKey())
                    .map(this::mapToResponse) // Changed to mapToResponse
                    .orElseGet(() -> {
                        job.setStatus(JobStatus.PENDING);
                        Job savedJob = jobRepository.save(job);
                        messagingTemplate.convertAndSend("/topic/jobs", mapToResponse(savedJob)); // Added broadcast
                        return mapToResponse(savedJob); // Changed to mapToResponse
                    });
        }

        job.setStatus(JobStatus.PENDING);
        Job savedJob = jobRepository.save(job);
        messagingTemplate.convertAndSend("/topic/jobs", mapToResponse(savedJob)); // Added broadcast
        return mapToResponse(savedJob); // Changed to mapToResponse
    }

    @GetMapping("/jobs")
    public List<JobResponse> getJobs() {
        return jobRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(this::mapToResponse) // Changed to mapToResponse
                .collect(Collectors.toList());
    }

    private JobResponse mapToResponse(Job job) {
        JobResponse response = new JobResponse();
        response.setId(job.getId());
        response.setType(job.getType());
        response.setStatus(job.getStatus().name());
        response.setPayload(job.getPayload());
        response.setResult(job.getResult());
        response.setRetries(job.getRetries());
        response.setCreatedAt(job.getCreatedAt());
        response.setUpdatedAt(job.getUpdatedAt());
        return response;
    }

    @GetMapping("/jobs/{id}")
    public JobResponse getJob(@PathVariable UUID id) {
        return jobRepository.findById(id)
                .map(this::mapToResponse)
                .orElseThrow(() -> new RuntimeException("Job not found"));
    }

    private Job toEntity(JobRequest request) {
        Job job = new Job();
        job.setType(request.getType());
        job.setPayload(request.getPayload());
        job.setIdempotencyKey(request.getIdempotencyKey());
        // Note: userId is not available here, set it in the controller method
        return job;
    }

    /**
     * Retrieves current job statistics.
     * Used for dashboard monitoring.
     *
     * @return A map of job counts by status
     */
    @GetMapping("/stats")
    public Map<String, Long> getStats() {
        Map<String, Long> stats = new HashMap<>();
        stats.put("pending", jobRepository.countByStatus(JobStatus.PENDING));
        stats.put("running", jobRepository.countByStatus(JobStatus.RUNNING));
        stats.put("completed", jobRepository.countByStatus(JobStatus.COMPLETED));
        stats.put("failed", jobRepository.countByStatus(JobStatus.FAILED));
        return stats;
    }
}
