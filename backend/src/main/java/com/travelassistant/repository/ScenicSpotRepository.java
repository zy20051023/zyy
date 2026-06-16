package com.travelassistant.repository;

import com.travelassistant.model.ScenicSpot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ScenicSpotRepository extends JpaRepository<ScenicSpot, Long> {
    List<ScenicSpot> findByCity(String city);

    Optional<ScenicSpot> findFirstByCityAndName(String city, String name);

    @Query("select distinct s.city from ScenicSpot s order by s.city")
    List<String> findDistinctCities();
}
