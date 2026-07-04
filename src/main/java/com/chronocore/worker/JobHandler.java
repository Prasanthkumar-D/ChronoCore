package com.chronocore.worker;

import com.chronocore.model.Job;

public interface JobHandler {
    String getHandlerName();

    // Each handler must implement execute
    void execute(Job job) throws Exception;
}
