package com.fitness.aiservice.model;


import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

@Data
public class Activity {

    private String Id;
    private String userId;
    private String activityType;
    private Integer duration;
    private Integer caloriesBurnied;
    private LocalDateTime startTime;
    private Map<String, Object> additionalMetrics;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

}
