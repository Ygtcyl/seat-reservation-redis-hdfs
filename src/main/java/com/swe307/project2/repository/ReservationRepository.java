package com.swe307.project2.repository;

import com.swe307.project2.dto.ReservationDTO;
import com.swe307.project2.entity.Reservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /** Ana JOIN sorgusu (Sayfa 1): reservation ⨝ student ⨝ place */
    String DTO = "SELECT new com.swe307.project2.dto.ReservationDTO(" +
                 "r.id, r.date, r.duration, r.reserved, " +
                 "s.id, s.name, s.department, " +
                 "p.id, p.building, p.floor, p.room, p.seat) " +
                 "FROM Reservation r JOIN r.student s JOIN r.place p ";

    @Query(DTO + "ORDER BY r.date DESC, r.id DESC")
    List<ReservationDTO> findAllWithJoin();

    @Query(DTO + "WHERE r.id = :id")
    Optional<ReservationDTO> findDtoById(@Param("id") Long id);

    @Query("SELECT COUNT(r) > 0 FROM Reservation r WHERE r.place.id = :placeId AND r.date = :day AND r.reserved = true")
    boolean placeTaken(@Param("placeId") Long placeId, @Param("day") LocalDate day);

    @Query("SELECT COUNT(r) > 0 FROM Reservation r WHERE r.student.id = :studentId AND r.date = :day AND r.reserved = true")
    boolean studentBusy(@Param("studentId") Long studentId, @Param("day") LocalDate day);

    long countByPlaceId(Long placeId);
}
