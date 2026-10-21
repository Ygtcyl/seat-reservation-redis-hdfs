package com.swe307.project2.controller;

import org.springframework.http.ResponseEntity;
import java.util.Locale;

/** Okuma uçlarına X-Data-Source (REDIS/POSTGRESQL) ve X-Response-Time-Ms başlıklarını ekler: cache kanıtı. */
final class Timing {
    private Timing() {}

    static <T> ResponseEntity<T> wrap(T body, boolean hit, long t0) {
        double ms = (System.nanoTime() - t0) / 1_000_000.0;
        return ResponseEntity.ok()
                .header("X-Data-Source", hit ? "REDIS (HIT)" : "POSTGRESQL (MISS)")
                .header("X-Response-Time-Ms", String.format(Locale.ROOT, "%.2f", ms))
                .header("Access-Control-Expose-Headers", "X-Data-Source, X-Response-Time-Ms")
                .body(body);
    }
}
