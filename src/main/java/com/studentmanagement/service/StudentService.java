package com.studentmanagement.service;

import com.studentmanagement.dto.AddressRequest;
import com.studentmanagement.dto.AddressResponse;
import com.studentmanagement.dto.StudentRequest;
import com.studentmanagement.dto.StudentResponse;

import java.util.List;

public interface StudentService {

    List<StudentResponse> getAllStudents();

    StudentResponse getStudentById(Long id);

    StudentResponse createStudent(StudentRequest request);

    StudentResponse updateStudent(Long id, StudentRequest request);

    void deleteStudent(Long id);

    AddressResponse getAddress(Long id);

    AddressResponse saveAddress(Long id, AddressRequest request);

    void deleteAddress(Long id);
}
