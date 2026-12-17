package com.studentmanagement.service.impl;

import com.studentmanagement.dto.AddressRequest;
import com.studentmanagement.dto.StudentRequest;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.entity.Address;
import com.studentmanagement.entity.Student;
import com.studentmanagement.exception.APIException;
import com.studentmanagement.exception.DuplicateEmailException;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.mapper.AddressMapperImpl;
import com.studentmanagement.mapper.StudentMapperImpl;
import com.studentmanagement.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringJUnitConfig({StudentServiceImpl.class, StudentMapperImpl.class, AddressMapperImpl.class})
class StudentServiceImplTest {

    @Autowired
    private StudentServiceImpl studentService;

    @MockitoBean
    private StudentRepository studentRepository;

    private static Student student(Long id, String email, Address address) {
        Student student = new Student();
        student.setId(id);
        student.setName("Jane");
        student.setEmail(email);
        student.setPassword("supersecret");
        student.setAddress(address);
        return student;
    }

    private static Address address(Long id) {
        return new Address(id, "1 Main St", "Pune", "MH", "411001", "India", null);
    }

    private static AddressRequest addressRequest() {
        return new AddressRequest("  1 Main St ", " Pune", "MH ", " 411001 ", "India");
    }

    // ---- read ----

    @Test
    void getAllStudents_mapsEntitiesWithAndWithoutAddress() {
        given(studentRepository.findAll()).willReturn(List.of(
                student(1L, "a@example.com", address(5L)),
                student(2L, "b@example.com", null)));

        List<StudentResponse> result = studentService.getAllStudents();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).address().city()).isEqualTo("Pune");
        assertThat(result.get(1).address()).isNull();
    }

    @Test
    void getStudentById_returnsStudent() {
        given(studentRepository.findById(1L)).willReturn(Optional.of(student(1L, "a@example.com", address(5L))));

        StudentResponse result = studentService.getStudentById(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("a@example.com");
        assertThat(result.address().id()).isEqualTo(5L);
    }

    @Test
    void getStudentById_whenMissing_throwsNotFound() {
        given(studentRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.getStudentById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getStudentById_withNonPositiveId_throwsApiException() {
        assertThatThrownBy(() -> studentService.getStudentById(0L)).isInstanceOf(APIException.class);
        assertThatThrownBy(() -> studentService.getStudentById(-1L)).isInstanceOf(APIException.class);
        assertThatThrownBy(() -> studentService.getStudentById(null)).isInstanceOf(APIException.class);
    }

    // ---- create ----

    @Test
    void createStudent_normalizesNameEmailAndAddress() {
        given(studentRepository.existsByEmail("jane@example.com")).willReturn(false);
        given(studentRepository.save(any(Student.class))).willAnswer(inv -> inv.getArgument(0));

        StudentResponse result = studentService.createStudent(
                new StudentRequest("  Jane ", "  Jane@Example.COM ", "supersecret", addressRequest()));

        assertThat(result.name()).isEqualTo("Jane");
        assertThat(result.email()).isEqualTo("jane@example.com");
        assertThat(result.address().street()).isEqualTo("1 Main St");
        assertThat(result.address().zipcode()).isEqualTo("411001");
    }

    @Test
    void createStudent_withoutAddress_savesStudentWithNullAddress() {
        given(studentRepository.save(any(Student.class))).willAnswer(inv -> inv.getArgument(0));

        StudentResponse result = studentService.createStudent(
                new StudentRequest("Jane", "jane@example.com", "supersecret", null));

        assertThat(result.address()).isNull();
    }

    @Test
    void createStudent_withDuplicateEmail_throwsAndDoesNotSave() {
        given(studentRepository.existsByEmail("jane@example.com")).willReturn(true);

        assertThatThrownBy(() -> studentService.createStudent(
                new StudentRequest("Jane", "JANE@example.com", "supersecret", null)))
                .isInstanceOf(DuplicateEmailException.class);

        verify(studentRepository, never()).save(any());
    }

    // ---- update / delete ----

    @Test
    void updateStudent_mutatesEntityAndKeepsAddress() {
        Student existing = student(1L, "old@example.com", address(5L));
        given(studentRepository.findById(1L)).willReturn(Optional.of(existing));
        given(studentRepository.existsByEmailAndIdNot("new@example.com", 1L)).willReturn(false);

        StudentResponse result = studentService.updateStudent(1L,
                new StudentRequest(" Jane Smith ", "New@Example.com", "newsecret1", addressRequest()));

        assertThat(result.name()).isEqualTo("Jane Smith");
        assertThat(existing.getEmail()).isEqualTo("new@example.com");
        assertThat(existing.getPassword()).isEqualTo("newsecret1");
        assertThat(existing.getAddress().getId()).isEqualTo(5L);
        verify(studentRepository, never()).save(any());
    }

    @Test
    void updateStudent_withDuplicateEmail_throws() {
        given(studentRepository.findById(1L)).willReturn(Optional.of(student(1L, "old@example.com", null)));
        given(studentRepository.existsByEmailAndIdNot("taken@example.com", 1L)).willReturn(true);

        assertThatThrownBy(() -> studentService.updateStudent(1L,
                new StudentRequest("Jane", "taken@example.com", "supersecret", null)))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void updateStudent_whenMissing_throwsNotFound() {
        given(studentRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.updateStudent(99L,
                new StudentRequest("Jane", "jane@example.com", "supersecret", null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteStudent_deletesFoundEntity() {
        Student existing = student(1L, "a@example.com", address(5L));
        given(studentRepository.findById(1L)).willReturn(Optional.of(existing));

        studentService.deleteStudent(1L);

        verify(studentRepository).delete(existing);
    }

    @Test
    void deleteStudent_whenMissing_throwsNotFoundAndDeletesNothing() {
        given(studentRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.deleteStudent(99L)).isInstanceOf(ResourceNotFoundException.class);

        verify(studentRepository, never()).delete(any());
    }

    // ---- address ----

    @Test
    void getStudentAddress_returnsAddress() {
        given(studentRepository.findById(1L)).willReturn(Optional.of(student(1L, "a@example.com", address(5L))));

        assertThat(studentService.getStudentAddress(1L).city()).isEqualTo("Pune");
    }

    @Test
    void getStudentAddress_whenStudentHasNone_throwsNotFound() {
        given(studentRepository.findById(1L)).willReturn(Optional.of(student(1L, "a@example.com", null)));

        assertThatThrownBy(() -> studentService.getStudentAddress(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateStudentAddress_updatesExistingAddressInPlace() {
        Address existing = address(5L);
        given(studentRepository.findById(1L)).willReturn(Optional.of(student(1L, "a@example.com", existing)));

        var result = studentService.updateStudentAddress(1L,
                new AddressRequest(" 2 High St ", "Delhi", "DL", "110001", " India "));

        assertThat(result.id()).isEqualTo(5L);
        assertThat(existing.getStreet()).isEqualTo("2 High St");
        assertThat(existing.getCity()).isEqualTo("Delhi");
        assertThat(existing.getCountry()).isEqualTo("India");
    }

    @Test
    void updateStudentAddress_whenNone_createsAndFlushes() {
        Student existing = student(1L, "a@example.com", null);
        given(studentRepository.findById(1L)).willReturn(Optional.of(existing));

        var result = studentService.updateStudentAddress(1L, addressRequest());

        assertThat(existing.getAddress()).isNotNull();
        assertThat(result.street()).isEqualTo("1 Main St");
        verify(studentRepository).flush();
    }

    @Test
    void updateStudentAddress_whenStudentMissing_throwsNotFound() {
        given(studentRepository.findById(99L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.updateStudentAddress(99L, addressRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
