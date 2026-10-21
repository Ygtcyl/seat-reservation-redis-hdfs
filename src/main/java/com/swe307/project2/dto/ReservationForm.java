package com.swe307.project2.dto;

import java.time.LocalDate;

/** Yeni rezervasyon isteği. date: boşsa bugün, duration: saat (1-8), boşsa 2. */
public record ReservationForm(Long studentId, Long placeId, LocalDate date, Integer duration) {
}
