package com.chronocore.worker;

import com.chronocore.model.Job;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SampleEmailHandler implements JobHandler {
    @Override
    public String getHandlerName() {
        return "EMAIL_HANDLER";
    }

    @Override
    public void execute(Job job) throws Exception {
        log.info("📧 Executing EMAIL job: {} with payload: {}",
                job.getName(), job.getPayload());

        // Simulate email sending
        Thread.sleep(500);

        log.info("✅ Email sent successfully for job: {}", job.getId());
    }
}
