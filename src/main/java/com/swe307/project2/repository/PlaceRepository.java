package com.swe307.project2.repository;

import com.swe307.project2.dto.PlaceDTO;
import com.swe307.project2.entity.Place;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PlaceRepository extends JpaRepository<Place, Long> {

    String DTO = "SELECT new com.swe307.project2.dto.PlaceDTO(p.id, p.building, p.floor, p.room, p.seat) FROM Place p ";

    @Query(DTO + "ORDER BY p.building, p.floor, p.room, p.seat")
    List<PlaceDTO> findAllDto();

    @Query(DTO + "WHERE p.id = :id")
    Optional<PlaceDTO> findDtoById(@Param("id") Long id);

    boolean existsByBuildingAndFloorAndRoomAndSeat(String building, int floor, String room, int seat);

    boolean existsByBuildingAndFloorAndRoomAndSeatAndIdNot(String building, int floor, String room, int seat, Long id);

    /** Aynı yere aynı anda iki rezervasyon yapılmasın diye satır kilidi (yarış durumu). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Place p WHERE p.id = :id")
    Optional<Place> lockById(@Param("id") Long id);
}
