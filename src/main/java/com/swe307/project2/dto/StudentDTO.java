package com.swe307.project2.dto;

import java.io.Serializable;

public record StudentDTO(Long id, String name, String department) implements Serializable {
}
