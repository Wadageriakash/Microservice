package com.fitness.activityservice.model;

import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String aggregateType; // e.g., "ACTIVITY"
    private String aggregateId;   // The activity ID

    @Column(columnDefinition = "TEXT")
    private String payload;       // JSON representation of your saved activity

    private boolean processed;
}