package com.example.powerdetection.repository;

import com.example.powerdetection.entity.TheftAlert;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TheftAlertRepository extends JpaRepository<TheftAlert, Long> {
    long countByReviewedFalse();
    long countByReviewedFalseAndHistory_Reading_Consumer_OwnerUser_Id(long ownerId);

    @EntityGraph(attributePaths = {"history", "history.reading", "history.reading.consumer"})
    List<TheftAlert> findAllByOrderByCreatedAtDesc();
}
