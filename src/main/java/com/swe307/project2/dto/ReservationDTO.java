package com.swe307.project2.dto;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Sayfa 1'in JOIN sonucu (düz nesne). Redis'e bu DTO yazılır (entity'nin LAZY proxy'leri serileştirilemez).
 * JOIN'ler: reservation ⨝ student (student_id) ⨝ place (place_id)
 */
public record ReservationDTO(
        Long id, LocalDate date, int duration, boolean reserved,   // reserved = is_reserved sütunu
        Long studentId, String studentName, String department,          // JOIN student
        Long placeId, String building, int floor, String room, int seat // JOIN place
) implements Serializable {
}
