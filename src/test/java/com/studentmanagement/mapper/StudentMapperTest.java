package com.studentmanagement.mapper;

import com.studentmanagement.config.TestConfig;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.entity.Address;
import com.studentmanagement.entity.Student;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static com.studentmanagement.fixtures.AddressTestData.anAddress;
import static com.studentmanagement.fixtures.StudentTestData.aStudent;
import static org.assertj.core.api.Assertions.assertThat;

@SpringJUnitConfig(TestConfig.class)
class StudentMapperTest {

    @Autowired
    private StudentMapper studentMapper;

    @Test
    void toEntity_mapsFieldsAndNestedAddress() {
        Student student = studentMapper.toEntity(aStudent().withAddress(anAddress()).request());

        assertThat(student.getId()).isNull();
        assertThat(student.getName()).isEqualTo("Jane Doe");
        assertThat(student.getPassword()).isEqualTo("supersecret");
        assertThat(student.getAddress().getId()).isNull();
        assertThat(student.getAddress().getCity()).isEqualTo("Pune");
    }

    @Test
    void toEntity_withoutAddress_leavesAddressNull() {
        Student student = studentMapper.toEntity(aStudent().request());

        assertThat(student.getAddress()).isNull();
    }

    @Test
    void toResponse_includesAddress() {
        StudentResponse response = studentMapper.toResponse(aStudent().withAddress(anAddress().withId(5L)).entity());

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.email()).isEqualTo("jane.doe@example.com");
        assertThat(response.address().id()).isEqualTo(5L);
        assertThat(response.address().country()).isEqualTo("India");
    }

    @Test
    void updateEntity_keepsIdAndExistingAddress() {
        Student student = aStudent().withAddress(anAddress().withId(5L).withCity("Old")).entity();
        Address existing = student.getAddress();

        studentMapper.updateEntity(
                aStudent().withName("Jane Smith").withAddress(anAddress().withCity("New")).request(), student);

        assertThat(student.getId()).isEqualTo(1L);
        assertThat(student.getName()).isEqualTo("Jane Smith");
        assertThat(student.getAddress()).isSameAs(existing);
        assertThat(student.getAddress().getCity()).isEqualTo("Old");
    }
}
