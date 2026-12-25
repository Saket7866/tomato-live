
package com.example.tomatolive.repository;

import com.example.tomatolive.entity.FoodOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<FoodOrder, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM FoodOrder o WHERE o.id = :id")
    Optional<FoodOrder> findForUpdate(@Param("id") UUID id);
}
