package com.travelassistant.scenicprice.repository;

import com.travelassistant.scenicprice.model.ScenicTicketPriceCandidate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScenicTicketPriceCandidateRepository extends JpaRepository<ScenicTicketPriceCandidate, Long> {
    List<ScenicTicketPriceCandidate> findByReviewStatusOrderByEligibilityScoreDescCreatedAtDesc(String reviewStatus);

    List<ScenicTicketPriceCandidate> findByReviewStatusAndCityContainingIgnoreCaseOrderByEligibilityScoreDescCreatedAtDesc(String reviewStatus,
                                                                                                                          String city);

    List<ScenicTicketPriceCandidate> findByReviewStatusAndSpotNameContainingIgnoreCaseOrderByEligibilityScoreDescCreatedAtDesc(String reviewStatus,
                                                                                                                              String spotName);

    List<ScenicTicketPriceCandidate> findByReviewStatusAndCityContainingIgnoreCaseAndSpotNameContainingIgnoreCaseOrderByEligibilityScoreDescCreatedAtDesc(String reviewStatus,
                                                                                                                                                         String city,
                                                                                                                                                         String spotName);

    Optional<ScenicTicketPriceCandidate> findFirstByCityAndSpotNameAndReviewStatusOrderByUpdatedAtDesc(String city,
                                                                                                       String spotName,
                                                                                                       String reviewStatus);
}
