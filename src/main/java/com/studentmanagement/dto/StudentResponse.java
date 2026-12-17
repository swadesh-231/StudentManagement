package com.studentmanagement.dto;

public record StudentResponse(
        Long id,
        String name,
        String email
) {
}
