package com.studentmanagement.repository;

import com.studentmanagement.entity.Address;
import com.studentmanagement.entity.Student;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static com.studentmanagement.fixtures.AddressTestData.anAddress;
import static com.studentmanagement.fixtures.StudentTestData.aStudent;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class StudentRepositoryTest {

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void save_assignsIdAndTimestamps() {
        Student saved = studentRepository.saveAndFlush(aStudent().newEntity());

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void save_cascadesAddress() {
        Student saved = studentRepository.saveAndFlush(aStudent().withAddress(anAddress()).newEntity());

        assertThat(saved.getAddress().getId()).isNotNull();
        assertThat(studentRepository.findById(saved.getId()).orElseThrow().getAddress().getCity()).isEqualTo("Pune");
    }

    @Test
    void save_withDuplicateEmail_violatesUniqueConstraint() {
        studentRepository.saveAndFlush(aStudent().newEntity());

        assertThatThrownBy(() -> studentRepository.saveAndFlush(aStudent().withName("Other").newEntity()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void existsByEmail_matchesStoredEmail() {
        studentRepository.saveAndFlush(aStudent().newEntity());

        assertThat(studentRepository.existsByEmail("jane.doe@example.com")).isTrue();
        assertThat(studentRepository.existsByEmail("nobody@example.com")).isFalse();
    }

    @Test
    void existsByEmailAndIdNot_ignoresTheStudentItself() {
        Student saved = studentRepository.saveAndFlush(aStudent().newEntity());

        assertThat(studentRepository.existsByEmailAndIdNot("jane.doe@example.com", saved.getId())).isFalse();
        assertThat(studentRepository.existsByEmailAndIdNot("jane.doe@example.com", saved.getId() + 1)).isTrue();
    }

    @Test
    void delete_removesAddressWithStudent() {
        Student saved = studentRepository.saveAndFlush(aStudent().withAddress(anAddress()).newEntity());

        Long addressId = saved.getAddress().getId();

        studentRepository.delete(saved);
        studentRepository.flush();
        entityManager.clear();

        assertThat(studentRepository.findById(saved.getId())).isEmpty();
        assertThat(entityManager.find(Address.class, addressId)).isNull();
    }
}
