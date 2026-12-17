package com.studentmanagement.controller;

import com.studentmanagement.exception.DuplicateEmailException;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static com.studentmanagement.fixtures.AddressTestData.anAddress;
import static com.studentmanagement.fixtures.StudentTestData.aStudent;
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

    private static final String BASE = "/api/v1/students";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentService studentService;

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void getAllStudents_returnsStudentsWithAndWithoutAddress() throws Exception {
        given(studentService.getAllStudents()).willReturn(List.of(
                aStudent().withAddress(anAddress()).response(),
                aStudent().withId(2L).response()));

        send(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].address.city").value("Pune"))
                .andExpect(jsonPath("$[1].address").isEmpty());
    }

    @Test
    void getStudentById_returnsStudentWithAddress() throws Exception {
        given(studentService.getStudentById(1L)).willReturn(aStudent().withAddress(anAddress()).response());

        send(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("jane.doe@example.com"))
                .andExpect(jsonPath("$.address.zipcode").value("411001"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void getStudentById_whenMissing_returns404() throws Exception {
        given(studentService.getStudentById(99L)).willThrow(new ResourceNotFoundException("Student", "id", 99L));

        send(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Student not found with id: 99"));
    }

    @Test
    void getStudentById_withNonNumericId_returns400() throws Exception {
        send(get(BASE + "/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void createStudent_withAddress_returns201() throws Exception {
        given(studentService.createStudent(any())).willReturn(aStudent().withAddress(anAddress()).response());

        send(post(BASE), aStudent().withAddress(anAddress()).json())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.address.street").value("1 Main St"));
    }

    @Test
    void createStudent_withoutAddress_returns201() throws Exception {
        given(studentService.createStudent(any())).willReturn(aStudent().response());

        send(post(BASE), aStudent().json())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address").isEmpty());
    }

    @Test
    void createStudent_withInvalidFields_returns400WithFieldErrors() throws Exception {
        send(post(BASE), aStudent().withName("").withEmail("not-an-email").withPassword("short").json())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.name").value("Name is required"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").value("Password must be between 8 and 64 characters"));

        verifyNoInteractions(studentService);
    }

    @Test
    void createStudent_withInvalidAddress_returns400WithNestedFieldErrors() throws Exception {
        send(post(BASE), aStudent().withAddress(anAddress().withZipcode("!!")).json())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['address.zipcode']").exists());

        verifyNoInteractions(studentService);
    }

    @Test
    void createStudent_withDuplicateEmail_returns409() throws Exception {
        given(studentService.createStudent(any())).willThrow(new DuplicateEmailException("jane.doe@example.com"));

        send(post(BASE), aStudent().json()).andExpect(status().isConflict());
    }

    @Test
    void createStudent_withMalformedBody_returns400() throws Exception {
        send(post(BASE), "{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or malformed"));
    }

    @Test
    void updateStudent_returns200() throws Exception {
        given(studentService.updateStudent(eq(1L), any())).willReturn(aStudent().withName("Jane Smith").response());

        send(put(BASE + "/1"), aStudent().withName("Jane Smith").json())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jane Smith"));
    }

    @Test
    void updateStudent_whenMissing_returns404() throws Exception {
        given(studentService.updateStudent(eq(99L), any())).willThrow(new ResourceNotFoundException("Student", "id", 99L));

        send(put(BASE + "/99"), aStudent().json()).andExpect(status().isNotFound());
    }

    @Test
    void updateStudent_withDuplicateEmail_returns409() throws Exception {
        given(studentService.updateStudent(eq(1L), any())).willThrow(new DuplicateEmailException("taken@example.com"));

        send(put(BASE + "/1"), aStudent().withEmail("taken@example.com").json()).andExpect(status().isConflict());
    }

    @Test
    void updateStudent_withInvalidBody_returns400() throws Exception {
        send(put(BASE + "/1"), aStudent().withEmail("bad").json())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        verifyNoInteractions(studentService);
    }

    @Test
    void deleteStudent_returns200() throws Exception {
        send(delete(BASE + "/1")).andExpect(status().isOk());

        verify(studentService).deleteStudent(1L);
    }

    @Test
    void deleteStudent_whenMissing_returns404() throws Exception {
        doThrow(new ResourceNotFoundException("Student", "id", 99L)).when(studentService).deleteStudent(99L);

        send(delete(BASE + "/99")).andExpect(status().isNotFound());
    }

    @Test
    void getStudentAddress_returns200() throws Exception {
        given(studentService.getStudentAddress(1L)).willReturn(anAddress().response());

        send(get(BASE + "/1/address"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.city").value("Pune"));
    }

    @Test
    void getStudentAddress_whenStudentHasNone_returns404() throws Exception {
        given(studentService.getStudentAddress(2L))
                .willThrow(new ResourceNotFoundException("Address of student", "id", 2L));

        send(get(BASE + "/2/address")).andExpect(status().isNotFound());
    }

    @Test
    void updateStudentAddress_returns200() throws Exception {
        given(studentService.updateStudentAddress(eq(1L), any())).willReturn(anAddress().withCity("Delhi").response());

        send(put(BASE + "/1/address"), anAddress().withCity("Delhi").json())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.city").value("Delhi"));
    }

    @Test
    void updateStudentAddress_whenStudentMissing_returns404() throws Exception {
        given(studentService.updateStudentAddress(eq(99L), any()))
                .willThrow(new ResourceNotFoundException("Student", "id", 99L));

        send(put(BASE + "/99/address"), anAddress().json()).andExpect(status().isNotFound());
    }

    @Test
    void updateStudentAddress_withInvalidBody_returns400() throws Exception {
        send(put(BASE + "/1/address"), anAddress().withStreet("").json())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.street").value("Street is required"));

        verifyNoInteractions(studentService);
    }
}
