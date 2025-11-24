package com.nurix.taskqueue;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface JobRepository extends JpaRepository<Job, UUID> {

    List<Job> findTop50ByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM Job j WHERE j.status = 'PENDING' ORDER BY j.createdAt ASC LIMIT 1")
    Optional<Job> findNextJobToProcess();

    Optional<Job> findByIdempotencyKey(String idempotencyKey);

    long countByStatus(JobStatus status);

    long countByUserIdAndStatusIn(String userId, List<JobStatus> statuses);

    List<Job> findByStatus(JobStatus status);
}
