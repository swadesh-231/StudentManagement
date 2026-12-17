package com.studentmanagement.dto;

public record AddressResponse(
        Long id,
        String street,
        String city,
        String state,
        String zipcode,
        String country
) {
}
