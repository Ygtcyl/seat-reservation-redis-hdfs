package com.swe307.project2.entity;

import jakarta.persistence.*;

/**
 * Rezerve edilebilen çalışma yeri: id, building, floor, room, seat.
 * Fotoğrafı HDFS'te durur (dosya adı place-{id}.{uzantı}); veritabanında ayrı bir sütun tutulmaz.
 */
@Entity
@Table(name = "place",
       uniqueConstraints = @UniqueConstraint(columnNames = {"building", "floor", "room", "seat"}))
public class Place {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String building;
    @Column(nullable = false)
    private int floor;
    @Column(nullable = false, length = 50)
    private String room;
    @Column(nullable = false)
    private int seat;

    public Place() {}
    public Place(String building, int floor, String room, int seat) {
        this.building = building; this.floor = floor; this.room = room; this.seat = seat;
    }
    public Long getId() { return id; }
    public String getBuilding() { return building; }
    public void setBuilding(String building) { this.building = building; }
    public int getFloor() { return floor; }
    public void setFloor(int floor) { this.floor = floor; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public int getSeat() { return seat; }
    public void setSeat(int seat) { this.seat = seat; }
}
