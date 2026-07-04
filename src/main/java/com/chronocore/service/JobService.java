package com.chronocore.service;

import com.chronocore.model.Job;
import com.chronocore.model.JobPriority;
import com.chronocore.model.JobStatus;
import com.chronocore.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepository;

    // ── Submit a DELAYED job ──────────────────────────────
    public Job submitDelayedJob(String name, String handlerName,
                                Map<String, Object> payload,
                                LocalDateTime executeAt,
                                JobPriority priority) {
        Job job = Job.builder()
                .name(name)
                .type("DELAYED")
                .status(JobStatus.PENDING)
                .priority(priority != null ? priority : JobPriority.MEDIUM)
                .handlerName(handlerName)
                .payload(payload)
                .executeAt(executeAt)
                .retryCount(0)
                .maxRetries(3)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Job saved = jobRepository.save(job);
        log.info("Submitted DELAYED job: {} scheduled at {}", saved.getId(), executeAt);
        return saved;
    }

    // ── Submit a CRON job ─────────────────────────────────
    public Job submitCronJob(String name, String handlerName,
                             Map<String, Object> payload,
                             String cronExpression,
                             JobPriority priority) {
        Job job = Job.builder()
                .name(name)
                .type("CRON")
                .status(JobStatus.PENDING)
                .priority(priority != null ? priority : JobPriority.MEDIUM)
                .handlerName(handlerName)
                .payload(payload)
                .cronExpression(cronExpression)
                .retryCount(0)
                .maxRetries(3)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Job saved = jobRepository.save(job);
        log.info("Submitted CRON job: {} with expression {}", saved.getId(), cronExpression);
        return saved;
    }

    public List<Job> getAllJobs() {
        return jobRepository.findAll();
    }

    public List<Job> getJobsByStatus(JobStatus status) {
        return jobRepository.findByStatus(status);
    }

    public List<Job> getDeadLetterJobs() {
        return jobRepository.findByStatusOrderByUpdatedAtDesc(JobStatus.DEAD);
    }

    public Job getJobById(String id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Job not found: " + id));
    }

    public Job markRunning(Job job) {
        job.setStatus(JobStatus.RUNNING);
        job.setLastExecutedAt(LocalDateTime.now());
        job.setUpdatedAt(LocalDateTime.now());
        return jobRepository.save(job);
    }

    public Job markCompleted(Job job) {
        job.setStatus(JobStatus.COMPLETED);
        job.setUpdatedAt(LocalDateTime.now());
        return jobRepository.save(job);
    }

    public Job markFailed(Job job, String reason) {
        job.setRetryCount(job.getRetryCount() + 1);
        job.setFailureReason(reason);
        job.setUpdatedAt(LocalDateTime.now());

        if (job.getRetryCount() >= job.getMaxRetries()) {
            job.setStatus(JobStatus.DEAD);
            log.warn("Job {} moved to Dead Letter Queue after {} retries",
                    job.getId(), job.getRetryCount());
        } else {
            job.setStatus(JobStatus.PENDING);
            // Exponential backoff — retry after 2^retryCount minutes
            job.setExecuteAt(LocalDateTime.now()
                    .plusMinutes((long) Math.pow(2, job.getRetryCount())));
            log.info("Job {} scheduled for retry {} at {}",
                    job.getId(), job.getRetryCount(), job.getExecuteAt());
        }

        return jobRepository.save(job);
    }

    // ── Retry a dead letter job manually ─────────────────
    public Job retryDeadJob(String jobId) {
        Job job = getJobById(jobId);
        if (job.getStatus() != JobStatus.DEAD) {
            throw new RuntimeException("Job is not in DEAD status");
        }
        job.setStatus(JobStatus.PENDING);
        job.setRetryCount(0);
        job.setFailureReason(null);
        job.setExecuteAt(LocalDateTime.now().plusMinutes(1));
        job.setUpdatedAt(LocalDateTime.now());
        log.info("Dead letter job {} manually retried", jobId);
        return jobRepository.save(job);
    }

    // ── Delete a job ──────────────────────────────────────
    public void deleteJob(String jobId) {
        jobRepository.deleteById(jobId);
        log.info("Job {} deleted", jobId);
    }
}