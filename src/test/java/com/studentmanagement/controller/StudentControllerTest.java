package com.studentmanagement.controller;

import com.studentmanagement.dto.AddressResponse;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.exception.DuplicateEmailException;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentController.class)
class StudentControllerTest {

    private static final AddressResponse ADDRESS =
            new AddressResponse(1L, "1 Main St", "Pune", "MH", "411001", "India");

    private static final String ADDRESS_JSON = """
            {"street":"1 Main St","city":"Pune","state":"MH","zipcode":"411001","country":"India"}""";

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

    @Test
    void createStudent_withAddress_returns201() throws Exception {
        given(studentService.createStudent(any()))
                .willReturn(new StudentResponse(1L, "Jane", "jane@example.com", ADDRESS));

        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jane","email":"jane@example.com","password":"supersecret","address":%s}"""
                                .formatted(ADDRESS_JSON)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.address.street").value("1 Main St"));
    }

    @Test
    void createStudent_withoutAddress_returns201() throws Exception {
        given(studentService.createStudent(any()))
                .willReturn(new StudentResponse(2L, "John", "john@example.com", null));

        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"John","email":"john@example.com","password":"supersecret"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address").isEmpty());
    }

    @Test
    void createStudent_withInvalidFields_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","email":"not-an-email","password":"short"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").value("Name is required"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").value("Password must be between 8 and 64 characters"));

        verifyNoInteractions(studentService);
    }

    @Test
    void createStudent_withInvalidAddress_returns400WithNestedFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jane","email":"jane@example.com","password":"supersecret",
                                 "address":{"street":"1 Main St","city":"Pune","state":"MH","zipcode":"!!","country":"India"}}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['address.zipcode']").exists());

        verifyNoInteractions(studentService);
    }

    @Test
    void createStudent_withDuplicateEmail_returns409() throws Exception {
        given(studentService.createStudent(any())).willThrow(new DuplicateEmailException("jane@example.com"));

        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jane","email":"jane@example.com","password":"supersecret"}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void createStudent_withMalformedBody_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or malformed"));
    }

    @Test
    void updateStudent_returns200() throws Exception {
        given(studentService.updateStudent(eq(1L), any()))
                .willReturn(new StudentResponse(1L, "Jane Smith", "smith@example.com", ADDRESS));

        mockMvc.perform(put("/api/v1/students/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jane Smith","email":"smith@example.com","password":"newsecret1"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jane Smith"));
    }

    @Test
    void updateStudent_whenMissing_returns404() throws Exception {
        given(studentService.updateStudent(eq(99L), any())).willThrow(new ResourceNotFoundException("Student", "id", 99L));

        mockMvc.perform(put("/api/v1/students/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jane","email":"jane@example.com","password":"supersecret"}"""))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStudent_withDuplicateEmail_returns409() throws Exception {
        given(studentService.updateStudent(eq(1L), any())).willThrow(new DuplicateEmailException("taken@example.com"));

        mockMvc.perform(put("/api/v1/students/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jane","email":"taken@example.com","password":"supersecret"}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void updateStudent_withInvalidBody_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/students/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Jane","email":"bad","password":"supersecret"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        verifyNoInteractions(studentService);
    }

    @Test
    void deleteStudent_returns200() throws Exception {
        mockMvc.perform(delete("/api/v1/students/1"))
                .andExpect(status().isOk());

        verify(studentService).deleteStudent(1L);
    }

    @Test
    void deleteStudent_whenMissing_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Student", "id", 99L)).when(studentService).deleteStudent(99L);

        mockMvc.perform(delete("/api/v1/students/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getStudentAddress_returns200() throws Exception {
        given(studentService.getStudentAddress(1L)).willReturn(ADDRESS);

        mockMvc.perform(get("/api/v1/students/1/address"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.city").value("Pune"));
    }

    @Test
    void getStudentAddress_whenStudentHasNone_returns404() throws Exception {
        given(studentService.getStudentAddress(2L))
                .willThrow(new ResourceNotFoundException("Address of student", "id", 2L));

        mockMvc.perform(get("/api/v1/students/2/address"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStudentAddress_returns200() throws Exception {
        given(studentService.updateStudentAddress(eq(1L), any()))
                .willReturn(new AddressResponse(1L, "2 High St", "Delhi", "DL", "110001", "India"));

        mockMvc.perform(put("/api/v1/students/1/address")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"street":"2 High St","city":"Delhi","state":"DL","zipcode":"110001","country":"India"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Delhi"));
    }

    @Test
    void updateStudentAddress_whenStudentMissing_returns404() throws Exception {
        given(studentService.updateStudentAddress(eq(99L), any()))
                .willThrow(new ResourceNotFoundException("Student", "id", 99L));

        mockMvc.perform(put("/api/v1/students/99/address")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ADDRESS_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStudentAddress_withInvalidBody_returns400() throws Exception {
        mockMvc.perform(put("/api/v1/students/1/address")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"street":"","city":"Pune","state":"MH","zipcode":"411001","country":"India"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.street").value("Street is required"));

        verifyNoInteractions(studentService);
    }
}
