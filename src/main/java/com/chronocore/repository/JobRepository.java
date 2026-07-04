package com.chronocore.repository;

import com.chronocore.model.Job;
import com.chronocore.model.JobStatus;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface JobRepository extends MongoRepository<Job, String> {
    List<Job> findByStatus(JobStatus status);

    List<Job> findByStatusAndExecuteAtBefore(JobStatus status, LocalDateTime now);

    List<Job> findByStatusAndCronExpressionIsNotNull(JobStatus status);

    List<Job> findByStatusOrderByPriorityDescCreatedAtAsc(JobStatus status);

    List<Job> findByStatusOrderByUpdatedAtDesc(JobStatus status);

    List<Job> findByTypeAndStatus(String type, JobStatus status);
}
