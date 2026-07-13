package com.fitness.activityservice.service;

import com.fitness.activityservice.model.OutboxEvent;
import com.fitness.activityservice.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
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
                // Build a raw message to prevent Spring from adding __TypeId__=String
                Message message = MessageBuilder
                        .withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .build();

                // Use send() instead of convertAndSend()
                rabbitTemplate.send(exchange, routingKey, message);

                event.setProcessed(true);
                outboxRepository.save(event);

                log.debug("Successfully published event ID: {}", event.getId());
            } catch (Exception e) {
                log.error("Failed to publish outbox event ID: {}", event.getId(), e);
            }
        }
    }
}