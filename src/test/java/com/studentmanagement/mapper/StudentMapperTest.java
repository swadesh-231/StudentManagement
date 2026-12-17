package com.studentmanagement.mapper;

import com.studentmanagement.config.TestConfig;
import com.studentmanagement.dto.AddressRequest;
import com.studentmanagement.dto.StudentRequest;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.entity.Address;
import com.studentmanagement.entity.Student;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;

@SpringJUnitConfig(TestConfig.class)
class StudentMapperTest {

    @Autowired
    private StudentMapper studentMapper;

    private static final AddressRequest ADDRESS =
            new AddressRequest("1 Main St", "Pune", "MH", "411001", "India");

    @Test
    void toEntity_mapsFieldsAndNestedAddress() {
        Student student = studentMapper.toEntity(new StudentRequest("Jane", "jane@example.com", "supersecret", ADDRESS));

        assertThat(student.getId()).isNull();
        assertThat(student.getName()).isEqualTo("Jane");
        assertThat(student.getPassword()).isEqualTo("supersecret");
        assertThat(student.getAddress().getId()).isNull();
        assertThat(student.getAddress().getCity()).isEqualTo("Pune");
    }

    @Test
    void toEntity_withoutAddress_leavesAddressNull() {
        Student student = studentMapper.toEntity(new StudentRequest("Jane", "jane@example.com", "supersecret", null));

        assertThat(student.getAddress()).isNull();
    }

    @Test
    void toResponse_omitsPasswordAndIncludesAddress() {
        Student student = new Student();
        student.setId(1L);
        student.setName("Jane");
        student.setEmail("jane@example.com");
        student.setPassword("supersecret");
        student.setAddress(new Address(5L, "1 Main St", "Pune", "MH", "411001", "India", student));

        StudentResponse response = studentMapper.toResponse(student);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("jane@example.com");
        assertThat(response.address().id()).isEqualTo(5L);
        assertThat(response.address().country()).isEqualTo("India");
    }

    @Test
    void updateEntity_keepsIdAndExistingAddress() {
        Address existing = new Address(5L, "Old St", "Old", "OL", "00000", "Old", null);
        Student student = new Student();
        student.setId(1L);
        student.setAddress(existing);

        studentMapper.updateEntity(new StudentRequest("Jane", "jane@example.com", "supersecret", ADDRESS), student);

        assertThat(student.getId()).isEqualTo(1L);
        assertThat(student.getName()).isEqualTo("Jane");
        assertThat(student.getAddress()).isSameAs(existing);
        assertThat(student.getAddress().getCity()).isEqualTo("Old");
    }
}
