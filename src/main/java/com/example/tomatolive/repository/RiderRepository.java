package com.example.tomatolive.repository;

import com.example.tomatolive.entity.Rider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface RiderRepository extends JpaRepository<Rider, UUID> {


    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Rider r
            SET r.activeLoad = r.activeLoad + 1
            WHERE r.id = :id
            AND r.activeLoad < r.capacity
            """)
    int tryAcquireSlot(@Param("id") UUID id);


    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE Rider r
            SET r.activeLoad = r.activeLoad - 1
            WHERE r.id = :id
            AND r.activeLoad > 0
            """)
    int releaseSlot(@Param("id") UUID id);
}
