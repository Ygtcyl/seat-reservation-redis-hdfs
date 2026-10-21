package com.swe307.project2.dto;

import java.io.Serializable;

public record PlaceDTO(Long id, String building, int floor, String room, int seat) implements Serializable {
}
