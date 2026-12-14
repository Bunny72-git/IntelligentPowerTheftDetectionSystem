package com.example.powerdetection.repository;

import com.example.powerdetection.entity.Consumer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConsumerRepository extends JpaRepository<Consumer, Long> {
    boolean existsByMeterNumber(String meterNumber);
    boolean existsByMeterNumberAndIdNot(String meterNumber, Long id);
    boolean existsByOwnerUser_Id(long ownerUserId);
    long countByOwnerUser_Id(long ownerUserId);
    List<Consumer> findAllByOwnerUser_IdOrderByNameAsc(long ownerUserId);
}
