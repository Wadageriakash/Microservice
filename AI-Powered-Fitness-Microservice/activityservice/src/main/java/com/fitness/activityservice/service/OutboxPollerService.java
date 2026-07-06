package com.fitness.activityservice.service;

import com.fitness.activityservice.model.OutboxEvent;
import com.fitness.activityservice.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxPollerService {

    private final OutboxRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.name}")
    private String exchange;

    @Value("${rabbitmq.routing.key}")
    private String routingKey;

    // Runs every 5 seconds. Adjust the fixedDelay based on your traffic needs.
    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void pollOutbox() {
        List<OutboxEvent> unprocessedEvents = outboxRepository.findByProcessedFalse();

        if (unprocessedEvents.isEmpty()) {
            return;
        }

        log.info("Found {} unprocessed outbox events", unprocessedEvents.size());

        for (OutboxEvent event : unprocessedEvents) {
            try {
                // Publish to RabbitMQ
                rabbitTemplate.convertAndSend(exchange, routingKey, event.getPayload());

                // Mark as processed only if publish succeeds
                event.setProcessed(true);
                outboxRepository.save(event);

                log.debug("Successfully published event ID: {}", event.getId());
            } catch (Exception e) {
                // Catching exception here ensures that if one message fails (e.g., broker disconnects),
                // the loop continues, or at the very least, it will be retried on the next poll.
                log.error("Failed to publish outbox event ID: {}", event.getId(), e);
            }
        }
    }
}