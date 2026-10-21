package com.swe307.project2.service;

import com.swe307.project2.dto.ReservationDTO;
import com.swe307.project2.dto.ReservationForm;
import com.swe307.project2.entity.Place;
import com.swe307.project2.entity.Reservation;
import com.swe307.project2.entity.Student;
import com.swe307.project2.repository.PlaceRepository;
import com.swe307.project2.repository.ReservationRepository;
import com.swe307.project2.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

/**
 * Rezervasyon CRUD + Redis cache (Cache-Aside).
 *
 * CACHE BÖLGELERİ:  reservationList (key 'all') | reservation (key id) | placeList | place
 *
 *  İŞLEM   | NE ZAMAN / NEREDE?                         | NEDEN?
 *  --------|--------------------------------------------|----------------------------------------------
 *  READ    | Önce REDIS. Yoksa PostgreSQL (JOIN) + Redis'e yaz | Okuma çok, yazma az: JOIN'li liste pahalı, cache ucuz.
 *  CREATE  | PostgreSQL'e yazılır -> reservation cache PUT; | Kaynak gerçek (source of truth) PostgreSQL'dir.
 *          | reservationList EVICT                       | Liste bayatladığı için silinir.
 *  UPDATE  | PostgreSQL (iptal/uzatma) -> cache PUT + EVICT | Tek kayıt güncel tutulur, liste yeniden hesaplanır.
 *  DELETE  | PostgreSQL'den silinir -> ilgili cache'ler EVICT | Silinen kayıt cache'te kalmamalı (tutarlılık).
 *
 *  Yazma HER ZAMAN PostgreSQL'e gider; Redis sadece okuma hızlandırıcıdır. TTL (10 dk) güvenlik ağıdır.
 *  DİKKAT: Aynı sınıf içinden this.metot() çağrısı proxy'yi atlar -> cache çalışmaz.
 */
@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    static final int DEFAULT_DURATION = 2;   // saat
    static final int MAX_DURATION = 8;       // saat

    private final ReservationRepository reservations;
    private final StudentRepository students;
    private final PlaceRepository places;

    public ReservationService(ReservationRepository reservations, StudentRepository students, PlaceRepository places) {
        this.reservations = reservations;
        this.students = students;
        this.places = places;
    }

    // ------------------------------------------------------------------ READ
    @Cacheable(value = "reservationList", key = "'all'")
    @Transactional(readOnly = true)
    public List<ReservationDTO> findAll() {
        log.warn(">>> CACHE MISS (reservationList): PostgreSQL'e JOIN sorgusu gönderiliyor...");
        return reservations.findAllWithJoin();
    }

    @Cacheable(value = "reservation", key = "#id")
    @Transactional(readOnly = true)
    public ReservationDTO findById(Long id) {
        log.warn(">>> CACHE MISS (reservation::{}): PostgreSQL'e sorgu gönderiliyor...", id);
        return reservations.findDtoById(id).orElseThrow(() -> notFound(id));
    }

    // ---------------------------------------------------------------- CREATE
    @Caching(put = @CachePut(value = "reservation", key = "#result.id()"),
             evict = @CacheEvict(value = "reservationList", allEntries = true))
    @Transactional
    public ReservationDTO create(ReservationForm f) {
        if (f.studentId() == null || f.placeId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Öğrenci ve yer seçilmeli");
        }
        LocalDate date = f.date() == null ? LocalDate.now() : f.date();
        if (date.isBefore(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Geçmiş tarihe rezervasyon yapılamaz");
        }
        int duration = f.duration() == null ? DEFAULT_DURATION : f.duration();
        if (duration < 1 || duration > MAX_DURATION) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Süre 1 ile " + MAX_DURATION + " saat arasında olmalı");
        }
        Student student = students.findById(f.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Geçersiz öğrenci"));
        // Yer satırını kilitle: aynı yere aynı anda gelen iki istekten yalnızca biri başarılı olur
        Place place = places.lockById(f.placeId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Geçersiz yer"));
        if (reservations.placeTaken(place.getId(), date)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bu yer seçilen tarihte zaten rezerve");
        }
        if (reservations.studentBusy(student.getId(), date)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Öğrencinin bu tarihte zaten aktif bir rezervasyonu var");
        }

        Reservation r = new Reservation();
        r.setStudent(student);
        r.setPlace(place);
        r.setDate(date);
        r.setDuration(duration);
        r.setReserved(true);
        Reservation saved = reservations.saveAndFlush(r);
        log.info(">>> CREATE: reservation={} -> PostgreSQL'e yazıldı, cache PUT + liste EVICT", saved.getId());
        return reservations.findDtoById(saved.getId()).orElseThrow();
    }

    // ---------------------------------------------------------------- UPDATE
    /** İptal: is_reserved = false. Kayıt silinmez, geçmişte görünür. */
    @Caching(put = @CachePut(value = "reservation", key = "#result.id()"),
             evict = @CacheEvict(value = "reservationList", allEntries = true))
    @Transactional
    public ReservationDTO cancel(Long id) {
        Reservation r = reservations.findById(id).orElseThrow(() -> notFound(id));
        if (!r.isReserved()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Rezervasyon zaten iptal edilmiş");
        }
        r.setReserved(false);
        reservations.saveAndFlush(r);
        log.info(">>> UPDATE(cancel): reservation={} -> PostgreSQL güncellendi, cache PUT + liste EVICT", id);
        return reservations.findDtoById(id).orElseThrow();
    }

    /** Süre uzatma: +1 saat (en fazla MAX_DURATION). Sadece geçerli rezervasyon. */
    @Caching(put = @CachePut(value = "reservation", key = "#result.id()"),
             evict = @CacheEvict(value = "reservationList", allEntries = true))
    @Transactional
    public ReservationDTO extend(Long id) {
        Reservation r = reservations.findById(id).orElseThrow(() -> notFound(id));
        if (!r.isReserved()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "İptal edilmiş rezervasyon uzatılamaz");
        }
        if (r.getDuration() >= MAX_DURATION) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Süre en fazla " + MAX_DURATION + " saat olabilir");
        }
        r.setDuration(r.getDuration() + 1);
        reservations.saveAndFlush(r);
        log.info(">>> UPDATE(extend): reservation={} -> PostgreSQL güncellendi, cache PUT + liste EVICT", id);
        return reservations.findDtoById(id).orElseThrow();
    }

    // ---------------------------------------------------------------- DELETE
    @Caching(evict = {@CacheEvict(value = "reservation", allEntries = true),
                      @CacheEvict(value = "reservationList", allEntries = true)})
    @Transactional
    public void delete(Long id) {
        Reservation r = reservations.findById(id).orElseThrow(() -> notFound(id));
        reservations.delete(r);
        log.info(">>> DELETE: reservation={} -> PostgreSQL'den silindi, ilgili cache'ler EVICT", id);
    }

    private ResponseStatusException notFound(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Rezervasyon bulunamadı: " + id);
    }
}
