package com.chronocore.controller;

import com.chronocore.model.Job;
import com.chronocore.model.JobPriority;
import com.chronocore.model.JobStatus;
import com.chronocore.service.JobService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {
    private final JobService jobService;

    // ── Submit a delayed job ──────────────────────────────
    // POST /api/jobs/delayed
    @PostMapping("/delayed")
    public ResponseEntity<Job> submitDelayedJob(@RequestBody DelayedJobRequest request) {
        Job job = jobService.submitDelayedJob(
                request.name(),
                request.handlerName(),
                request.payload(),
                request.executeAt(),
                request.priority()
        );
        return ResponseEntity.ok(job);
    }

    // ── Submit a cron job ─────────────────────────────────
    // POST /api/jobs/cron
    @PostMapping("/cron")
    public ResponseEntity<Job> submitCronJob(@RequestBody CronJobRequest request) {
        Job job = jobService.submitCronJob(
                request.name(),
                request.handlerName(),
                request.payload(),
                request.cronExpression(),
                request.priority()
        );
        return ResponseEntity.ok(job);
    }

    // ── Get all jobs ───────────────────────────────────────
    // GET /api/jobs
    @GetMapping
    public ResponseEntity<List<Job>> getAllJobs() {
        return ResponseEntity.ok(jobService.getAllJobs());
    }

    // ── Get jobs by status ─────────────────────────────────
    // GET /api/jobs/status/{status}
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Job>> getJobsByStatus(@PathVariable JobStatus status) {
        return ResponseEntity.ok(jobService.getJobsByStatus(status));
    }

    // ── Get dead letter jobs ───────────────────────────────
    // GET /api/jobs/dead-letter
    @GetMapping("/dead-letter")
    public ResponseEntity<List<Job>> getDeadLetterJobs() {
        return ResponseEntity.ok(jobService.getDeadLetterJobs());
    }

    // ── Get job by ID ───────────────────────────────────────
    // GET /api/jobs/{id}
    @GetMapping("/{id}")
    public ResponseEntity<Job> getJobById(@PathVariable String id) {
        return ResponseEntity.ok(jobService.getJobById(id));
    }

    // ── Retry a dead letter job ────────────────────────────
    // POST /api/jobs/{id}/retry
    @PostMapping("/{id}/retry")
    public ResponseEntity<Job> retryJob(@PathVariable String id) {
        return ResponseEntity.ok(jobService.retryDeadJob(id));
    }

    // ── Delete a job ────────────────────────────────────────
    // DELETE /api/jobs/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteJob(@PathVariable String id) {
        jobService.deleteJob(id);
        return ResponseEntity.noContent().build();
    }

    // ── Request DTOs ────────────────────────────────────────
    public record DelayedJobRequest(
            String name,
            String handlerName,
            Map<String, Object> payload,
            LocalDateTime executeAt,
            JobPriority priority
    ) {}

    public record CronJobRequest(
            String name,
            String handlerName,
            Map<String, Object> payload,
            String cronExpression,
            JobPriority priority
    ) {}
}
