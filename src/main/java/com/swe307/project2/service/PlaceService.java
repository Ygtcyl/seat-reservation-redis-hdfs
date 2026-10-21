package com.swe307.project2.service;

import com.swe307.project2.dto.PlaceDTO;
import com.swe307.project2.entity.Place;
import com.swe307.project2.repository.PlaceRepository;
import com.swe307.project2.repository.ReservationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Yer (place) CRUD. Fotoğraf HDFS'e yüklenir (place-{id}.{uzantı}); PostgreSQL'de ayrı sütun tutulmaz.
 * Yer bilgisi rezervasyon listesinde de göründüğü için değişiklikte reservation cache'leri de silinir.
 */
@Service
public class PlaceService {

    private static final Logger log = LoggerFactory.getLogger(PlaceService.class);
    /** Kabul edilen fotoğraf türleri (SVG bilerek yok: tarayıcıda script çalıştırabilir). */
    private static final Map<String, String> IMAGE_TYPES =
            Map.of("image/jpeg", "jpg", "image/png", "png", "image/gif", "gif", "image/webp", "webp");

    private final PlaceRepository places;
    private final ReservationRepository reservations;
    private final HdfsService hdfs;

    public PlaceService(PlaceRepository places, ReservationRepository reservations, HdfsService hdfs) {
        this.places = places;
        this.reservations = reservations;
        this.hdfs = hdfs;
    }

    @Cacheable(value = "placeList", key = "'all'")
    @Transactional(readOnly = true)
    public List<PlaceDTO> findAll() {
        log.warn(">>> CACHE MISS (placeList): PostgreSQL'e sorgu gönderiliyor...");
        return places.findAllDto();
    }

    @Cacheable(value = "place", key = "#id")
    @Transactional(readOnly = true)
    public PlaceDTO findById(Long id) {
        log.warn(">>> CACHE MISS (place::{}): PostgreSQL'e sorgu gönderiliyor...", id);
        return places.findDtoById(id).orElseThrow(() -> notFound(id));
    }

    @Caching(put = @CachePut(value = "place", key = "#result.id()"),
             evict = @CacheEvict(value = "placeList", allEntries = true))
    @Transactional
    public PlaceDTO create(String building, int floor, String room, int seat, MultipartFile photo) {
        String ext = photoExtension(photo);                       // geçersizse DB'ye hiç dokunmadan reddet
        validate(building, room, seat);
        if (places.existsByBuildingAndFloorAndRoomAndSeat(building.trim(), floor, room.trim(), seat)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bu yer zaten kayıtlı");
        }
        Place p = new Place(building.trim(), floor, room.trim(), seat);
        Place saved = places.saveAndFlush(p);
        if (ext != null) storePhoto(saved.getId(), ext, photo);   // dosya HDFS'e
        log.info(">>> CREATE: place={} -> PostgreSQL'e yazıldı{}", saved.getId(), ext != null ? " (fotoğraf HDFS'te)" : "");
        return places.findDtoById(saved.getId()).orElseThrow();
    }

    @Caching(put = @CachePut(value = "place", key = "#result.id()"),
             evict = {@CacheEvict(value = "placeList", allEntries = true),
                      @CacheEvict(value = "reservationList", allEntries = true),
                      @CacheEvict(value = "reservation", allEntries = true)})
    @Transactional
    public PlaceDTO update(Long id, String building, int floor, String room, int seat, MultipartFile photo) {
        String ext = photoExtension(photo);
        validate(building, room, seat);
        Place p = places.lockById(id).orElseThrow(() -> notFound(id));
        if (places.existsByBuildingAndFloorAndRoomAndSeatAndIdNot(building.trim(), floor, room.trim(), seat, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bu yer zaten kayıtlı");
        }
        p.setBuilding(building.trim());
        p.setFloor(floor);
        p.setRoom(room.trim());
        p.setSeat(seat);
        places.saveAndFlush(p);
        if (ext != null) storePhoto(id, ext, photo);              // eski fotoğraf HDFS'ten silinir
        log.info(">>> UPDATE: place={} -> PostgreSQL güncellendi, cache PUT + EVICT", id);
        return places.findDtoById(id).orElseThrow();
    }

    @Caching(evict = {@CacheEvict(value = "place", allEntries = true),
                      @CacheEvict(value = "placeList", allEntries = true)})
    @Transactional
    public void delete(Long id) {
        Place p = places.findById(id).orElseThrow(() -> notFound(id));
        if (reservations.countByPlaceId(id) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Rezervasyonu olan yer silinemez");
        }
        places.delete(p);
        // HDFS dosyası yalnızca veritabanı işlemi başarıyla commit edilirse silinir
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() { hdfs.deletePlacePhoto(id); }
        });
        log.info(">>> DELETE: place={} -> PostgreSQL'den silindi, fotoğraf commit sonrası HDFS'ten silinecek", id);
    }

    private void validate(String building, String room, int seat) {
        if (building == null || building.isBlank() || room == null || room.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bina ve oda boş olamaz");
        }
        if (seat < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Koltuk numarası en az 1 olmalı");
        }
    }

    /** Fotoğraf yoksa null; resim değilse 400. Uzantı istemcinin dosya adından değil içerik türünden gelir. */
    private String photoExtension(MultipartFile file) {
        if (file == null || file.isEmpty()) return null;
        String ext = IMAGE_TYPES.get(file.getContentType());
        if (ext == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sadece JPG, PNG, GIF veya WEBP yüklenebilir");
        }
        return ext;
    }

    private void storePhoto(Long placeId, String ext, MultipartFile file) {
        try (var in = file.getInputStream()) {
            hdfs.savePlacePhoto(placeId, ext, in);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "HDFS'e yazılamadı: " + e.getMessage());
        }
    }

    private ResponseStatusException notFound(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Yer bulunamadı: " + id);
    }
}
