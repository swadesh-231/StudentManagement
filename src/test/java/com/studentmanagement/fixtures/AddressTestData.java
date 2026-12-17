package com.studentmanagement.fixtures;

import com.studentmanagement.dto.AddressRequest;
import com.studentmanagement.dto.AddressResponse;
import com.studentmanagement.entity.Address;

public final class AddressTestData {

    private Long id = 1L;
    private String street = "1 Main St";
    private String city = "Pune";
    private String state = "MH";
    private String zipcode = "411001";
    private String country = "India";

    private AddressTestData() {
    }

    public static AddressTestData anAddress() {
        return new AddressTestData();
    }

    public AddressTestData withId(Long id) {
        this.id = id;
        return this;
    }

    public AddressTestData withStreet(String street) {
        this.street = street;
        return this;
    }

    public AddressTestData withCity(String city) {
        this.city = city;
        return this;
    }

    public AddressTestData withState(String state) {
        this.state = state;
        return this;
    }

    public AddressTestData withZipcode(String zipcode) {
        this.zipcode = zipcode;
        return this;
    }

    public AddressTestData withCountry(String country) {
        this.country = country;
        return this;
    }

    public Address entity() {
        return new Address(id, street, city, state, zipcode, country, null);
    }

    public Address newEntity() {
        return new Address(null, street, city, state, zipcode, country, null);
    }

    public AddressRequest request() {
        return new AddressRequest(street, city, state, zipcode, country);
    }

    public AddressResponse response() {
        return new AddressResponse(id, street, city, state, zipcode, country);
    }

    public String json() {
        return """
                {"street":"%s","city":"%s","state":"%s","zipcode":"%s","country":"%s"}"""
                .formatted(street, city, state, zipcode, country);
    }
}
