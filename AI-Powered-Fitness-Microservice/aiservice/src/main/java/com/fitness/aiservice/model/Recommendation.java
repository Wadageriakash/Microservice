package com.fitness.aiservice.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Data
@Builder
@Table(name="ai_recommendation")
@AllArgsConstructor
@NoArgsConstructor
public class Recommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;
    private String activityId;
    private String userId;
    private String activityType;

    @Column(columnDefinition = "TEXT")
    private String recommendation;
    @Column(columnDefinition = "TEXT")
    private List<String> improvements;
    @Column(columnDefinition = "TEXT")
    private List<String> suggestions;
    @Column(columnDefinition = "TEXT")
    private List<String> safety;

    @CreationTimestamp
    private LocalDateTime createdAt;

}

//package com.fitness.aiservice.model;
//
//import jakarta.persistence.*;
//import lombok.AllArgsConstructor;
//import lombok.Builder;
//import lombok.Data;
//import lombok.NoArgsConstructor;
//import org.hibernate.annotations.CreationTimestamp;
//import org.hibernate.annotations.JdbcTypeCode;
//import org.hibernate.type.SqlTypes;
//
//import java.time.LocalDateTime;
//import java.util.List;
//
//@Entity
//@Data
//@Builder
//@Table(name="ai_recommendation")
//@AllArgsConstructor
//@NoArgsConstructor
//public class Recommendation {
//
//    @Id
//    @GeneratedValue(strategy = GenerationType.UUID)
//    private String id;
//    private String activityId;
//    private String userId;
//    private String activityType;
//
//    @Column(columnDefinition = "TEXT")
//    private String recommendation;
//
//    // Fixed: Telling Hibernate to map this List as JSON
//    @JdbcTypeCode(SqlTypes.JSON)
//    @Column(columnDefinition = "jsonb")
//    private List<String> improvements;
//
//    // Fixed: Telling Hibernate to map this List as JSON
//    @JdbcTypeCode(SqlTypes.JSON)
//    @Column(columnDefinition = "jsonb")
//    private List<String> suggestions;
//
//    // Fixed: Telling Hibernate to map this List as JSON
//    @JdbcTypeCode(SqlTypes.JSON)
//    @Column(columnDefinition = "jsonb")
//    private List<String> safety;
//
//    @CreationTimestamp
//    private LocalDateTime createdAt;
//
//}