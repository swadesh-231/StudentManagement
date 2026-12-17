package com.studentmanagement.service.impl;

import com.studentmanagement.dto.AddressRequest;
import com.studentmanagement.dto.AddressResponse;
import com.studentmanagement.dto.StudentRequest;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.entity.Address;
import com.studentmanagement.entity.Student;
import com.studentmanagement.exception.APIException;
import com.studentmanagement.exception.DuplicateEmailException;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.mapper.AddressMapper;
import com.studentmanagement.mapper.StudentMapper;
import com.studentmanagement.repository.StudentRepository;
import com.studentmanagement.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final StudentMapper studentMapper;
    private final AddressMapper addressMapper;

    @Override
    public List<StudentResponse> getAllStudents() {
        return studentMapper.toResponseList(studentRepository.findAll());
    }

    @Override
    public StudentResponse getStudentById(Long id) {
        return studentMapper.toResponse(findStudent(id));
    }

    @Override
    @Transactional
    public StudentResponse createStudent(StudentRequest request) {
        StudentRequest normalized = normalize(request);
        if (studentRepository.existsByEmail(normalized.email())) {
            throw new DuplicateEmailException(normalized.email());
        }
        Student student = studentRepository.save(studentMapper.toEntity(normalized));
        return studentMapper.toResponse(student);
    }

    @Override
    @Transactional
    public StudentResponse updateStudent(Long id, StudentRequest request) {
        Student student = findStudent(id);
        StudentRequest normalized = normalize(request);
        if (studentRepository.existsByEmailAndIdNot(normalized.email(), id)) {
            throw new DuplicateEmailException(normalized.email());
        }
        studentMapper.updateEntity(normalized, student);
        return studentMapper.toResponse(student);
    }

    @Override
    @Transactional
    public void deleteStudent(Long id) {
        studentRepository.delete(findStudent(id));
    }

    @Override
    public AddressResponse getAddress(Long id) {
        Address address = findStudent(id).getAddress();
        if (address == null) {
            throw new ResourceNotFoundException("Address", "studentId", id);
        }
        return addressMapper.toResponse(address);
    }

    @Override
    @Transactional
    public AddressResponse saveAddress(Long id, AddressRequest request) {
        Student student = findStudent(id);
        AddressRequest normalized = normalize(request);
        if (student.getAddress() == null) {
            Address address = addressMapper.toEntity(normalized);
            address.setStudent(student);
            student.setAddress(address);
            studentRepository.saveAndFlush(student);
        } else {
            addressMapper.updateEntity(normalized, student.getAddress());
        }
        return addressMapper.toResponse(student.getAddress());
    }

    @Override
    @Transactional
    public void deleteAddress(Long id) {
        Student student = findStudent(id);
        if (student.getAddress() == null) {
            throw new ResourceNotFoundException("Address", "studentId", id);
        }
        student.setAddress(null);
    }

    private Student findStudent(Long id) {
        if (id == null || id <= 0) {
            throw new APIException("Student id must be a positive number");
        }
        return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student", "id", id));
    }

    private StudentRequest normalize(StudentRequest request) {
        return new StudentRequest(
                request.name().strip(),
                request.email().strip().toLowerCase(Locale.ROOT),
                request.password());
    }

    private AddressRequest normalize(AddressRequest request) {
        return new AddressRequest(
                request.street().strip(),
                request.city().strip(),
                request.state().strip(),
                request.zipcode().strip(),
                request.country().strip());
    }
}
