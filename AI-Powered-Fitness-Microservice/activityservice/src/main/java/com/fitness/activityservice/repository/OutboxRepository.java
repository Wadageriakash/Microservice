package com.fitness.activityservice.repository;

import com.fitness.activityservice.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxRepository extends JpaRepository<OutboxEvent, UUID> {
    // Corrected generic type from Integer to UUID to match the entity's @Id

    // Fetch all events where processed is false
    List<OutboxEvent> findByProcessedFalse();
}