package com.fitness.activityservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.activityservice.dto.ActivityRequest;
import com.fitness.activityservice.dto.ActivityResponse;
import com.fitness.activityservice.model.Activity;
import com.fitness.activityservice.model.ActivityType;
import com.fitness.activityservice.model.OutboxEvent;
import com.fitness.activityservice.repository.ActivityRepository;
import com.fitness.activityservice.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final UserValidationService userValidationService;
    private final RabbitTemplate rabbitTemplate;

    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper; // Injection for JSON conversion

    @Value("${rabbitmq.exchange.name}")
    private String exchange;
    @Value("${rabbitmq.routing.key}")
    private String routingKey;

    @Transactional
    public  ActivityResponse trackActivity(ActivityRequest request) {

        // validating user which is synchronous communication
        boolean isValidUser = Boolean.TRUE.equals(userValidationService.validateUser(request.getUserId()));
        if(!isValidUser){
            throw new RuntimeException("Invalid User: " + request.getUserId());
        }

        Activity activity = Activity.builder()
                .userId(request.getUserId())
                .activityType(request.getActivityType())
                .duration(request.getDuration())
                .caloriesBurnied(request.getCaloriesBurnied())
                .startTime(request.getStartTime())
                .additionalMetrics(request.getAdditionalMetrics())
                .build();

        Activity savedActivity =  activityRepository.save(activity);

//        // publish to rabbitmq for the ai processing
//        try{
//            // Publishing to Rbbitmq is the asynchronous communication
//            rabbitTemplate.convertAndSend(exchange, routingKey, savedActivity);
//        } catch (Exception e){
//            log.error("Failed to publish RabbitMq :", e);
//        }
        // Instead of publishing to RabbitMQ directly, save to Outbox Table
        try {
            String jsonPayload = objectMapper.writeValueAsString(savedActivity);

            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateType("ACTIVITY_TRACKED")
                    .aggregateId(savedActivity.getId())
                    .payload(jsonPayload)
                    .processed(false)
                    .build();

            outboxRepository.save(outboxEvent);

        } catch (Exception e) {
            log.error("Failed to map activity to outbox payload", e);
            throw new RuntimeException("Failed to prepare activity event", e);
        }

        return mapToResponse(savedActivity);

    }

    private ActivityResponse mapToResponse(Activity activity){
        ActivityResponse activityResponse = new ActivityResponse();
        activityResponse.setActivityType(activity.getActivityType());
        activityResponse.setId(activity.getId());
        activityResponse.setDuration(activity.getDuration());
        activityResponse.setAdditionalMetrics(activity.getAdditionalMetrics());
        activityResponse.setStartTime(activity.getStartTime());
        activityResponse.setCreatedAt(activity.getCreatedAt());
        activityResponse.setCaloriesBurnied(activity.getCaloriesBurnied());
        activityResponse.setUpdatedAt(activity.getUpdatedAt());
        activityResponse.setUserId(activity.getUserId());

        return activityResponse;

    }

    public  List<ActivityResponse> getUserActivity(String userId) {
       List<Activity> response =  activityRepository.findByUserId(userId);
        return response.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

    }

    public  ActivityResponse getActivityById(String activityId) {
        return activityRepository.findById(activityId).map(this::mapToResponse)
                .orElseThrow(() -> new RuntimeException("Activity not found with Id:"+ activityId));
    }
}
