package com.swe307.project2.controller;

import com.swe307.project2.dto.StudentDTO;
import com.swe307.project2.repository.StudentRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Form açılır listesi için küçük, nadiren değişen veri (cache'lenmez, doğrudan PostgreSQL). */
@RestController
@RequestMapping("/api")
public class LookupController {
    private final StudentRepository students;

    public LookupController(StudentRepository students) {
        this.students = students;
    }

    @GetMapping("/students")
    public List<StudentDTO> students() { return students.findAllDto(); }
}
