package com.studentmanagement.controller;

import com.studentmanagement.dto.AddressResponse;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentController.class)
class StudentControllerTest {

    private static final AddressResponse ADDRESS =
            new AddressResponse(1L, "1 Main St", "Pune", "MH", "411001", "India");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    @Test
    void getAllStudents_returnsStudentsWithAddress() throws Exception {
        given(studentService.getAllStudents()).willReturn(List.of(
                new StudentResponse(1L, "Jane", "jane@example.com", ADDRESS),
                new StudentResponse(2L, "John", "john@example.com", null)));

        mockMvc.perform(get("/api/v1/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].address.city").value("Pune"))
                .andExpect(jsonPath("$[1].address").isEmpty());
    }

    @Test
    void getStudentById_returnsStudentWithAddress() throws Exception {
        given(studentService.getStudentById(1L))
                .willReturn(new StudentResponse(1L, "Jane", "jane@example.com", ADDRESS));

        mockMvc.perform(get("/api/v1/students/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.address.zipcode").value("411001"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void getStudentById_whenMissing_returns404() throws Exception {
        given(studentService.getStudentById(99L)).willThrow(new ResourceNotFoundException("Student", "id", 99L));

        mockMvc.perform(get("/api/v1/students/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Student not found with id: 99"));
    }

    @Test
    void getStudentById_withNonNumericId_returns400() throws Exception {
        mockMvc.perform(get("/api/v1/students/abc"))
                .andExpect(status().isBadRequest());
    }
}
