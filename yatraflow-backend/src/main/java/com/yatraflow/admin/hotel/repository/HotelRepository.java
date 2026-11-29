package com.yatraflow.admin.hotel.repository;

import com.yatraflow.admin.hotel.entity.Hotel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface HotelRepository extends JpaRepository<Hotel, Long> , JpaSpecificationExecutor<Hotel> {

    Optional<Hotel> findBySlug(String slug);

    boolean existsByHotelCode(String hotelCode);

    boolean existsBySlug(String slug);

    boolean existsByNameIgnoreCaseAndLocationId(String name, Long locationId);

    boolean existsByNameIgnoreCaseAndLocationIdAndIdNot(
            String name,
            Long locationId,
            Long hotelId
    );
}
