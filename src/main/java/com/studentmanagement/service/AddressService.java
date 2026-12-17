package com.studentmanagement.service;

import com.studentmanagement.dto.AddressRequest;
import com.studentmanagement.dto.AddressResponse;

import java.util.List;

public interface AddressService {

    List<AddressResponse> getAllAddresses();

    AddressResponse getAddressById(Long id);

    AddressResponse createAddress(AddressRequest request);

    AddressResponse updateAddress(Long id, AddressRequest request);

    void deleteAddress(Long id);
}
