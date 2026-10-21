package com.swe307.project2.controller;

import com.swe307.project2.dto.ReservationDTO;
import com.swe307.project2.dto.ReservationForm;
import com.swe307.project2.service.ReservationService;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService service;
    private final CacheManager cacheManager;

    public ReservationController(ReservationService service, CacheManager cacheManager) {
        this.service = service;
        this.cacheManager = cacheManager;
    }

    @GetMapping
    public ResponseEntity<List<ReservationDTO>> list() {
        boolean hit = cached("reservationList", "all");      // çağrıdan ÖNCE Redis'e bak
        long t0 = System.nanoTime();
        return Timing.wrap(service.findAll(), hit, t0);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservationDTO> get(@PathVariable Long id) {
        boolean hit = cached("reservation", id);
        long t0 = System.nanoTime();
        return Timing.wrap(service.findById(id), hit, t0);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservationDTO create(@RequestBody ReservationForm form) {
        return service.create(form);
    }

    @PostMapping("/{id}/cancel")
    public ReservationDTO cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @PostMapping("/{id}/extend")
    public ReservationDTO extend(@PathVariable Long id) {
        return service.extend(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    private boolean cached(String name, Object key) {
        Cache c = cacheManager.getCache(name);
        return c != null && c.get(key) != null;
    }
}
