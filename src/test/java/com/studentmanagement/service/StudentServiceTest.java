package com.studentmanagement.service;

import com.studentmanagement.config.TestConfig;
import com.studentmanagement.dto.AddressResponse;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.entity.Address;
import com.studentmanagement.entity.Student;
import com.studentmanagement.exception.APIException;
import com.studentmanagement.exception.DuplicateEmailException;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;
import java.util.Optional;

import static com.studentmanagement.fixtures.AddressTestData.anAddress;
import static com.studentmanagement.fixtures.StudentTestData.aStudent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringJUnitConfig({StudentService.class, TestConfig.class})
class StudentServiceTest {

    @Autowired
    private StudentService studentService;

    @MockitoBean
    private StudentRepository studentRepository;

    private void givenStored(Student student) {
        given(studentRepository.findById(student.getId())).willReturn(Optional.of(student));
    }

    private void givenNoStudent(Long id) {
        given(studentRepository.findById(id)).willReturn(Optional.empty());
    }

    @Test
    void getAllStudents_mapsEntitiesWithAndWithoutAddress() {
        given(studentRepository.findAll()).willReturn(List.of(
                aStudent().withAddress(anAddress().withId(5L)).entity(),
                aStudent().withId(2L).withEmail("b@example.com").entity()));

        List<StudentResponse> result = studentService.getAllStudents();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).address().city()).isEqualTo("Pune");
        assertThat(result.get(1).address()).isNull();
    }

    @Test
    void getStudentById_returnsStudent() {
        givenStored(aStudent().withAddress(anAddress().withId(5L)).entity());

        StudentResponse result = studentService.getStudentById(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("jane.doe@example.com");
        assertThat(result.address().id()).isEqualTo(5L);
    }

    @Test
    void getStudentById_whenMissing_throwsNotFound() {
        givenNoStudent(99L);

        assertThatThrownBy(() -> studentService.getStudentById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getStudentById_withNonPositiveId_throwsApiException() {
        assertThatThrownBy(() -> studentService.getStudentById(0L)).isInstanceOf(APIException.class);
        assertThatThrownBy(() -> studentService.getStudentById(-1L)).isInstanceOf(APIException.class);
        assertThatThrownBy(() -> studentService.getStudentById(null)).isInstanceOf(APIException.class);
    }

    @Test
    void createStudent_normalizesNameEmailAndAddress() {
        given(studentRepository.save(any(Student.class))).willAnswer(inv -> inv.getArgument(0));
        var request = aStudent()
                .withName("  Jane ")
                .withEmail("  Jane.Doe@Example.COM ")
                .withAddress(anAddress().withStreet("  1 Main St ").withZipcode(" 411001 "))
                .request();

        StudentResponse result = studentService.createStudent(request);

        assertThat(result.name()).isEqualTo("Jane");
        assertThat(result.email()).isEqualTo("jane.doe@example.com");
        assertThat(result.address().street()).isEqualTo("1 Main St");
        assertThat(result.address().zipcode()).isEqualTo("411001");
    }

    @Test
    void createStudent_withoutAddress_savesStudentWithNullAddress() {
        given(studentRepository.save(any(Student.class))).willAnswer(inv -> inv.getArgument(0));

        StudentResponse result = studentService.createStudent(aStudent().request());

        assertThat(result.address()).isNull();
    }

    @Test
    void createStudent_withDuplicateEmail_throwsAndDoesNotSave() {
        given(studentRepository.existsByEmail("jane.doe@example.com")).willReturn(true);

        assertThatThrownBy(() -> studentService.createStudent(aStudent().withEmail("JANE.DOE@example.com").request()))
                .isInstanceOf(DuplicateEmailException.class);

        verify(studentRepository, never()).save(any());
    }

    @Test
    void updateStudent_mutatesEntityAndKeepsAddress() {
        Student existing = aStudent().withEmail("old@example.com").withAddress(anAddress().withId(5L)).entity();
        givenStored(existing);

        StudentResponse result = studentService.updateStudent(1L,
                aStudent().withName(" Jane Smith ").withEmail("New@Example.com").withPassword("newsecret1")
                        .withAddress(anAddress().withCity("Ignored")).request());

        assertThat(result.name()).isEqualTo("Jane Smith");
        assertThat(existing.getEmail()).isEqualTo("new@example.com");
        assertThat(existing.getPassword()).isEqualTo("newsecret1");
        assertThat(existing.getAddress().getId()).isEqualTo(5L);
        assertThat(existing.getAddress().getCity()).isEqualTo("Pune");
        verify(studentRepository, never()).save(any());
    }

    @Test
    void updateStudent_withDuplicateEmail_throws() {
        givenStored(aStudent().entity());
        given(studentRepository.existsByEmailAndIdNot("taken@example.com", 1L)).willReturn(true);

        assertThatThrownBy(() -> studentService.updateStudent(1L, aStudent().withEmail("taken@example.com").request()))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void updateStudent_whenMissing_throwsNotFound() {
        givenNoStudent(99L);

        assertThatThrownBy(() -> studentService.updateStudent(99L, aStudent().request()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteStudent_deletesFoundEntity() {
        Student existing = aStudent().withAddress(anAddress()).entity();
        givenStored(existing);

        studentService.deleteStudent(1L);

        verify(studentRepository).delete(existing);
    }

    @Test
    void deleteStudent_whenMissing_throwsNotFoundAndDeletesNothing() {
        givenNoStudent(99L);

        assertThatThrownBy(() -> studentService.deleteStudent(99L)).isInstanceOf(ResourceNotFoundException.class);

        verify(studentRepository, never()).delete(any());
    }

    @Test
    void getStudentAddress_returnsAddress() {
        givenStored(aStudent().withAddress(anAddress()).entity());

        assertThat(studentService.getStudentAddress(1L).city()).isEqualTo("Pune");
    }

    @Test
    void getStudentAddress_whenStudentHasNone_throwsNotFound() {
        givenStored(aStudent().entity());

        assertThatThrownBy(() -> studentService.getStudentAddress(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStudentAddress_updatesExistingAddressInPlace() {
        Student existing = aStudent().withAddress(anAddress().withId(5L)).entity();
        Address address = existing.getAddress();
        givenStored(existing);

        AddressResponse result = studentService.updateStudentAddress(1L,
                anAddress().withStreet(" 2 High St ").withCity("Delhi").withCountry(" India ").request());

        assertThat(result.id()).isEqualTo(5L);
        assertThat(address.getStreet()).isEqualTo("2 High St");
        assertThat(address.getCity()).isEqualTo("Delhi");
        assertThat(address.getCountry()).isEqualTo("India");
    }

    @Test
    void updateStudentAddress_whenNone_createsAndFlushes() {
        Student existing = aStudent().entity();
        givenStored(existing);

        AddressResponse result = studentService.updateStudentAddress(1L, anAddress().request());

        assertThat(existing.getAddress()).isNotNull();
        assertThat(result.street()).isEqualTo("1 Main St");
        verify(studentRepository).flush();
    }

    @Test
    void updateStudentAddress_whenStudentMissing_throwsNotFound() {
        givenNoStudent(99L);

        assertThatThrownBy(() -> studentService.updateStudentAddress(99L, anAddress().request()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
