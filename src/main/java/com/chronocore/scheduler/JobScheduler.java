package com.chronocore.scheduler;

import com.chronocore.model.Job;
import com.chronocore.model.JobStatus;
import com.chronocore.repository.JobRepository;
import com.chronocore.worker.WorkerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Component
@RequiredArgsConstructor
public class JobScheduler {
    private final JobRepository jobRepository;
    private final WorkerService workerService;
    private final RedisTemplate<String, Object> redisTemplate;

    // Worker pool — 5 concurrent job executions
    private final ExecutorService workerPool = Executors.newFixedThreadPool(5);

    private static final String LOCK_PREFIX = "chronocore:lock:";
    private static final Duration LOCK_TIMEOUT = Duration.ofSeconds(30);

    // ── Runs every 5 seconds — picks up due jobs ──────────
    @Scheduled(fixedRate = 5000)
    public void pollAndExecuteJobs() {
        LocalDateTime now = LocalDateTime.now();

        // Find PENDING delayed jobs that are due
        List<Job> dueJobs = jobRepository.findByStatusAndExecuteAtBefore(
                JobStatus.PENDING, now);

        // Also include PENDING jobs with no executeAt (immediate jobs)
        List<Job> immediateJobs = jobRepository.findByStatus(JobStatus.PENDING)
                .stream()
                .filter(j -> j.getExecuteAt() == null && j.getCronExpression() == null)
                .toList();

        List<Job> allDue = new java.util.ArrayList<>();
        allDue.addAll(dueJobs);
        allDue.addAll(immediateJobs);

        if (allDue.isEmpty()) {
            return;
        }

        // ── PRIORITY QUEUE LOGIC ───────────────────────────
        // Sort by priority (CRITICAL > HIGH > MEDIUM > LOW), then by creation time
        List<Job> sortedJobs = allDue.stream()
                .sorted(Comparator
                        .comparing(this::priorityWeight, Comparator.reverseOrder())
                        .thenComparing(Job::getCreatedAt))
                .toList();

        log.info("🔍 Found {} due jobs — processing in priority order", sortedJobs.size());

        for (Job job : sortedJobs) {
            // Submit to worker pool — distributed lock prevents double execution
            workerPool.submit(() -> processJobWithLock(job));
        }
    }

    // ── Distributed Lock using Redis ──────────────────────
    private void processJobWithLock(Job job) {
        String lockKey = LOCK_PREFIX + job.getId();

        // Try to acquire lock — only one worker node can process this job
        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, "LOCKED", LOCK_TIMEOUT);

        if (Boolean.TRUE.equals(acquired)) {
            try {
                log.info("🔒 Lock acquired for job: {}", job.getId());
                workerService.executeJob(job);
            } finally {
                redisTemplate.delete(lockKey);
                log.info("🔓 Lock released for job: {}", job.getId());
            }
        } else {
            log.debug("⏭️  Job {} already being processed by another worker — skipping",
                    job.getId());
        }
    }

    // ── Priority weight for sorting ───────────────────────
    private int priorityWeight(Job job) {
        if (job.getPriority() == null) return 1;
        return switch (job.getPriority()) {
            case CRITICAL -> 4;
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
        };
    }
}
