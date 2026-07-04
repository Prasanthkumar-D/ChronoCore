package com.chronocore.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "jobs")
public class Job {
    @Id
    private String id;

    private String name;
    private String type;
    private JobStatus status;
    private JobPriority priority;

    private String cronExpression;
    private LocalDateTime executeAt;

    private String handlerName;
    private Map<String, Object> payload;

    private int retryCount;
    private int maxRetries;

    private String failureReason;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastExecutedAt;
}
