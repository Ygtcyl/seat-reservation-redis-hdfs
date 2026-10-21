package com.swe307.project2.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * Rezervasyon: id, date, duration, is_reserved, student_id, place_id.
 *  - duration    : süre, saat cinsinden (1-8)
 *  - is_reserved : true = geçerli rezervasyon, false = iptal edilmiş
 */
@Entity
@Table(name = "reservation")
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "date", nullable = false)
    private LocalDate date;
    @Column(nullable = false)
    private int duration;
    @Column(name = "is_reserved", nullable = false)
    private boolean reserved = true;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id")
    private Student student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id")
    private Place place;

    public Reservation() {}
    public Long getId() { return id; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }
    public boolean isReserved() { return reserved; }
    public void setReserved(boolean reserved) { this.reserved = reserved; }
    public Student getStudent() { return student; }
    public void setStudent(Student student) { this.student = student; }
    public Place getPlace() { return place; }
    public void setPlace(Place place) { this.place = place; }
}
