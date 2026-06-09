package com.travelassistant.user.repository;

import com.travelassistant.user.model.UserTravelPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserTravelPlanRepository extends JpaRepository<UserTravelPlan, Long> {
    List<UserTravelPlan> findByUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<UserTravelPlan> findByIdAndUserId(Long id, Long userId);
}
