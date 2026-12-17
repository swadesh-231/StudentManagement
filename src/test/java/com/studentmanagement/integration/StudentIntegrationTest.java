package com.studentmanagement.integration;

import com.jayway.jsonpath.JsonPath;
import com.studentmanagement.fixtures.StudentTestData;
import com.studentmanagement.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static com.studentmanagement.fixtures.AddressTestData.anAddress;
import static com.studentmanagement.fixtures.StudentTestData.aStudent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentIntegrationTest {

    private static final String BASE = "/api/v1/students";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StudentRepository studentRepository;

    @BeforeEach
    void cleanDatabase() {
        studentRepository.deleteAll();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long createStudent(StudentTestData student) throws Exception {
        String body = send(post(BASE), student.json())
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void createStudent_withAddress_isReadableByIdAndAddressEndpoint() throws Exception {
        long id = createStudent(aStudent().withAddress(anAddress()));

        mockMvc.perform(get(BASE + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("jane.doe@example.com"))
                .andExpect(jsonPath("$.address.city").value("Pune"))
                .andExpect(jsonPath("$.password").doesNotExist());
        mockMvc.perform(get(BASE + "/" + id + "/address"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zipcode").value("411001"));
    }

    @Test
    void createStudent_lowercasesEmailAndRejectsCaseInsensitiveDuplicate() throws Exception {
        createStudent(aStudent().withEmail("Jane.Doe@Example.COM"));

        send(post(BASE), aStudent().withEmail("JANE.DOE@example.com").json())
                .andExpect(status().isConflict());
        assertThat(studentRepository.findAll()).singleElement()
                .satisfies(student -> assertThat(student.getEmail()).isEqualTo("jane.doe@example.com"));
    }

    @Test
    void getAllStudents_listsEveryCreatedStudent() throws Exception {
        createStudent(aStudent());
        createStudent(aStudent().withEmail("john@example.com").withAddress(anAddress()));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void updateStudent_changesDetailsAndKeepsAddress() throws Exception {
        long id = createStudent(aStudent().withAddress(anAddress()));

        send(put(BASE + "/" + id), aStudent().withName("Jane Smith").withEmail("smith@example.com").json())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jane Smith"))
                .andExpect(jsonPath("$.address.city").value("Pune"));
    }

    @Test
    void updateStudent_withEmailOfAnotherStudent_returns409() throws Exception {
        createStudent(aStudent());
        long id = createStudent(aStudent().withEmail("john@example.com"));

        send(put(BASE + "/" + id), aStudent().json()).andExpect(status().isConflict());
    }

    @Test
    void updateStudentAddress_createsThenUpdatesTheSameAddress() throws Exception {
        long id = createStudent(aStudent());
        mockMvc.perform(get(BASE + "/" + id + "/address")).andExpect(status().isNotFound());

        String created = send(put(BASE + "/" + id + "/address"), anAddress().json())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andReturn().getResponse().getContentAsString();

        send(put(BASE + "/" + id + "/address"), anAddress().withCity("Delhi").json())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(JsonPath.<Number>read(created, "$.id").longValue()))
                .andExpect(jsonPath("$.city").value("Delhi"));
        mockMvc.perform(get(BASE + "/" + id))
                .andExpect(jsonPath("$.address.city").value("Delhi"));
    }

    @Test
    void deleteStudent_removesStudentAndItsAddress() throws Exception {
        long id = createStudent(aStudent().withAddress(anAddress()));

        mockMvc.perform(delete(BASE + "/" + id)).andExpect(status().isOk());

        mockMvc.perform(get(BASE + "/" + id)).andExpect(status().isNotFound());
        mockMvc.perform(get(BASE + "/" + id + "/address")).andExpect(status().isNotFound());
    }

    @Test
    void invalidRequests_areRejectedWithoutPersisting() throws Exception {
        send(post(BASE), aStudent().withEmail("bad").withAddress(anAddress().withZipcode("!!")).json())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors['address.zipcode']").exists());
        mockMvc.perform(get(BASE + "/0")).andExpect(status().isBadRequest());

        assertThat(studentRepository.count()).isZero();
    }
}
