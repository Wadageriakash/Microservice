package com.fitness.aiservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.aiservice.model.Activity;
import com.fitness.aiservice.model.Recommendation;
import com.fitness.aiservice.repository.RecommendationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.nio.charset.StandardCharsets;
import org.springframework.amqp.core.Message;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityMessageListener {

    @Value("${rabbitmq.queue.name}")
    private String queueName;

    private final ActivityAiService aiService;
    private final RecommendationRepository recommendationRepository;
    private final ObjectMapper objectMapper; // Inject ObjectMapper

//    @RabbitListener(queues = "activity.queue")
//    public void processActivity(String activityJson) { // Accept String instead of Activity
//        try {
//            // Manually deserialize the JSON string into your object
//            Activity activity = objectMapper.readValue(activityJson, Activity.class);
//
//            log.info("Received Activity for processing: {} ", activity.getId());
//
//            Recommendation recommendation = aiService.generateRecommendation(activity);
//            recommendationRepository.save(recommendation);
//
//        } catch (JsonProcessingException e) {
//            log.error("Failed to deserialize Activity JSON: {}", activityJson, e);
//            // Handle parsing failure (e.g., send to Dead Letter Queue)
//        }
//    }
@RabbitListener(queues = "activity.queue")
public void processActivity(org.springframework.amqp.core.Message message) {

    try {
        String activityJson = new String(message.getBody(), StandardCharsets.UTF_8);

        log.info("Received JSON : {}", activityJson);

        Activity activity = objectMapper.readValue(activityJson, Activity.class);

        Recommendation recommendation = aiService.generateRecommendation(activity);
        recommendationRepository.save(recommendation);

    } catch (Exception e) {
        log.error("Error", e);
    }
}
}