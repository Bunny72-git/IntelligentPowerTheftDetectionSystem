package com.example.powerdetection.repository;

import com.example.powerdetection.entity.MeterReading;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Sort;

public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {
    List<MeterReading> findTop5ByConsumer_IdOrderByRecordedAtDesc(long consumerId);
    boolean existsByConsumer_Id(long consumerId);
    long countByConsumer_OwnerUser_Id(long ownerUserId);
    @Query("select coalesce(sum(r.consumptionKwh), 0) from MeterReading r")
    BigDecimal sumConsumptionKwh();
    @Query("select coalesce(sum(r.consumptionKwh), 0) from MeterReading r where r.consumer.ownerUser.id = :ownerId")
    BigDecimal sumConsumptionKwhByOwner(@Param("ownerId") long ownerId);
    List<MeterReading> findByRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(
            Instant start, Instant end);
    List<MeterReading> findByConsumer_OwnerUser_IdAndRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(
            long ownerId, Instant start, Instant end);
    List<MeterReading> findAllBy(Sort sort);
}
