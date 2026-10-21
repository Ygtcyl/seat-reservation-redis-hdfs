package com.swe307.project2.service;

import com.swe307.project2.entity.Place;
import com.swe307.project2.entity.Reservation;
import com.swe307.project2.entity.Student;
import com.swe307.project2.repository.PlaceRepository;
import com.swe307.project2.repository.ReservationRepository;
import com.swe307.project2.repository.StudentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Tablolar boşsa örnek veri yükler. Yer fotoğrafları arayüzden HDFS'e yüklenir. */
@Component
public class DataInitializer implements CommandLineRunner {

    private final StudentRepository students;
    private final PlaceRepository places;
    private final ReservationRepository reservations;

    public DataInitializer(StudentRepository students, PlaceRepository places, ReservationRepository reservations) {
        this.students = students;
        this.places = places;
        this.reservations = reservations;
    }

    @Override
    public void run(String... args) {
        if (students.count() > 0) return;

        Student ayse = students.save(new Student("Ayşe Yılmaz", "Yazılım Mühendisliği"));
        Student mehmet = students.save(new Student("Mehmet Kaya", "Bilgisayar Mühendisliği"));
        Student zeynep = students.save(new Student("Zeynep Demir", "Yazılım Mühendisliği"));
        Student can = students.save(new Student("Can Öztürk", "Elektrik-Elektronik Mühendisliği"));

        // Merkez Kütüphane: 1. kat A-101 (4 koltuk), 2. kat B-201 (3 koltuk); Mühendislik Fakültesi: 3. kat Lab-3 (3 koltuk)
        List<Place> all = new ArrayList<>();
        for (int seat = 1; seat <= 4; seat++) all.add(places.save(new Place("Merkez Kütüphane", 1, "A-101", seat)));
        for (int seat = 1; seat <= 3; seat++) all.add(places.save(new Place("Merkez Kütüphane", 2, "B-201", seat)));
        for (int seat = 1; seat <= 3; seat++) all.add(places.save(new Place("Mühendislik Fakültesi", 3, "Lab-3", seat)));

        LocalDate today = LocalDate.now();
        reserve(ayse, all.get(0), today, 2, true);                 // bugün
        reserve(mehmet, all.get(1), today, 3, true);               // bugün
        reserve(zeynep, all.get(4), today.plusDays(1), 4, true);   // yarın
        reserve(can, all.get(7), today.plusDays(2), 1, true);      // 2 gün sonra
        reserve(ayse, all.get(5), today.minusDays(3), 2, true);    // geçmiş (tamamlanmış)
        reserve(mehmet, all.get(2), today.plusDays(1), 2, false);  // iptal edilmiş
    }

    private void reserve(Student s, Place p, LocalDate date, int duration, boolean reserved) {
        Reservation r = new Reservation();
        r.setStudent(s);
        r.setPlace(p);
        r.setDate(date);
        r.setDuration(duration);
        r.setReserved(reserved);
        reservations.save(r);
    }
}
