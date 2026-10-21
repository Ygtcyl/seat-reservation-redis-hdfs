package com.swe307.project2.controller;

import com.swe307.project2.dto.PlaceDTO;
import com.swe307.project2.service.PlaceService;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/places")
public class PlaceController {

    private final PlaceService service;
    private final CacheManager cacheManager;

    public PlaceController(PlaceService service, CacheManager cacheManager) {
        this.service = service;
        this.cacheManager = cacheManager;
    }

    @GetMapping
    public ResponseEntity<List<PlaceDTO>> list() {
        Cache c = cacheManager.getCache("placeList");
        boolean hit = c != null && c.get("all") != null;       // çağrıdan ÖNCE Redis'e bak
        long t0 = System.nanoTime();
        return Timing.wrap(service.findAll(), hit, t0);
    }

    @GetMapping("/{id}")
    public PlaceDTO get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping(consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    public PlaceDTO create(@RequestParam String building, @RequestParam int floor,
                           @RequestParam String room, @RequestParam int seat,
                           @RequestParam(required = false) MultipartFile photo) {
        return service.create(building, floor, room, seat, photo);
    }

    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    public PlaceDTO update(@PathVariable Long id, @RequestParam String building, @RequestParam int floor,
                           @RequestParam String room, @RequestParam int seat,
                           @RequestParam(required = false) MultipartFile photo) {
        return service.update(id, building, floor, room, seat, photo);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
