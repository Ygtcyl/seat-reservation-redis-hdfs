package com.swe307.project2.repository;

import com.swe307.project2.dto.StudentDTO;
import com.swe307.project2.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long> {
    @Query("SELECT new com.swe307.project2.dto.StudentDTO(s.id, s.name, s.department) FROM Student s ORDER BY s.name")
    List<StudentDTO> findAllDto();
}
