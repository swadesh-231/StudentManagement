package com.studentmanagement.fixtures;

import com.studentmanagement.dto.StudentRequest;
import com.studentmanagement.dto.StudentResponse;
import com.studentmanagement.entity.Student;

public final class StudentTestData {

    private Long id = 1L;
    private String name = "Jane Doe";
    private String email = "jane.doe@example.com";
    private String password = "supersecret";
    private AddressTestData address;

    private StudentTestData() {
    }

    public static StudentTestData aStudent() {
        return new StudentTestData();
    }

    public StudentTestData withId(Long id) {
        this.id = id;
        return this;
    }

    public StudentTestData withName(String name) {
        this.name = name;
        return this;
    }

    public StudentTestData withEmail(String email) {
        this.email = email;
        return this;
    }

    public StudentTestData withPassword(String password) {
        this.password = password;
        return this;
    }

    public StudentTestData withAddress(AddressTestData address) {
        this.address = address;
        return this;
    }

    public StudentTestData withoutAddress() {
        this.address = null;
        return this;
    }

    public Student entity() {
        Student student = newEntity();
        student.setId(id);
        if (address != null) {
            student.setAddress(address.entity());
        }
        return student;
    }

    public Student newEntity() {
        Student student = new Student();
        student.setName(name);
        student.setEmail(email);
        student.setPassword(password);
        if (address != null) {
            student.setAddress(address.newEntity());
        }
        return student;
    }

    public StudentRequest request() {
        return new StudentRequest(name, email, password, address == null ? null : address.request());
    }

    public StudentResponse response() {
        return new StudentResponse(id, name, email, address == null ? null : address.response());
    }

    public String json() {
        String base = """
                "name":"%s","email":"%s","password":"%s\"""".formatted(name, email, password);
        return address == null
                ? "{" + base + "}"
                : "{" + base + ",\"address\":" + address.json() + "}";
    }
}
