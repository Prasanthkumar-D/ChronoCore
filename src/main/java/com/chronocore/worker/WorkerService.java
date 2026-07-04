package com.chronocore.worker;

import com.chronocore.model.Job;
import com.chronocore.service.JobService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class WorkerService {
    private final JobService jobService;
    private final Map<String, JobHandler> handlerMap;

    // Auto-registers all JobHandler beans by their handler name
    public WorkerService(JobService jobService, List<JobHandler> handlers) {
        this.jobService = jobService;
        this.handlerMap = handlers.stream()
                .collect(Collectors.toMap(
                        JobHandler::getHandlerName,
                        Function.identity()
                ));
        log.info("Registered {} job handlers: {}",
                handlerMap.size(), handlerMap.keySet());
    }

    // Execute a single job
    public void executeJob(Job job) {
        JobHandler handler = handlerMap.get(job.getHandlerName());

        if (handler == null) {
            log.error("No handler found for: {}", job.getHandlerName());
            jobService.markFailed(job, "No handler found: " + job.getHandlerName());
            return;
        }

        try {
            log.info("⚙️  Executing job: {} [{}] with handler: {}",
                    job.getId(), job.getPriority(), job.getHandlerName());

            jobService.markRunning(job);
            handler.execute(job);
            jobService.markCompleted(job);

            log.info("✅ Job completed: {}", job.getId());

        } catch (Exception e) {
            log.error("❌ Job failed: {} — {}", job.getId(), e.getMessage());
            jobService.markFailed(job, e.getMessage());
        }
    }
}
