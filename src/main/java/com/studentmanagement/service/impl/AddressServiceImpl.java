package com.studentmanagement.service.impl;

import com.studentmanagement.dto.AddressRequest;
import com.studentmanagement.dto.AddressResponse;
import com.studentmanagement.entity.Address;
import com.studentmanagement.exception.APIException;
import com.studentmanagement.exception.ResourceInUseException;
import com.studentmanagement.exception.ResourceNotFoundException;
import com.studentmanagement.mapper.AddressMapper;
import com.studentmanagement.repository.AddressRepository;
import com.studentmanagement.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final AddressMapper addressMapper;

    @Override
    public List<AddressResponse> getAllAddresses() {
        return addressMapper.toResponseList(addressRepository.findAll());
    }

    @Override
    public AddressResponse getAddressById(Long id) {
        return addressMapper.toResponse(findAddress(id));
    }

    @Override
    @Transactional
    public AddressResponse createAddress(AddressRequest request) {
        Address address = addressRepository.save(addressMapper.toEntity(normalize(request)));
        return addressMapper.toResponse(address);
    }

    @Override
    @Transactional
    public AddressResponse updateAddress(Long id, AddressRequest request) {
        Address address = findAddress(id);
        addressMapper.updateEntity(normalize(request), address);
        return addressMapper.toResponse(address);
    }

    @Override
    @Transactional
    public void deleteAddress(Long id) {
        Address address = findAddress(id);
        if (address.getStudent() != null) {
            throw new ResourceInUseException("Address", id, "a student");
        }
        addressRepository.delete(address);
    }

    private Address findAddress(Long id) {
        if (id == null || id <= 0) {
            throw new APIException("Address id must be a positive number");
        }
        return addressRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", id));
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
