package com.chronocore.worker;

import com.chronocore.model.Job;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SampleReportHandler implements JobHandler{
    @Override
    public String getHandlerName() {
        return "REPORT_HANDLER";
    }

    @Override
    public void execute(Job job) throws Exception {
        log.info("📊 Executing REPORT job: {} with payload: {}",
                job.getName(), job.getPayload());

        // Simulate report generation
        Thread.sleep(1000);

        log.info("✅ Report generated successfully for job: {}", job.getId());
    }
}
