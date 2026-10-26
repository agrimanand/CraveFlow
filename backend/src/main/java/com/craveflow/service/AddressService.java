package com.craveflow.service;

import com.craveflow.dto.AddressResponseDto;
import com.craveflow.dto.CreateAddressRequest;
import com.craveflow.dto.UpdateAddressRequest;
import com.craveflow.entity.Address;
import com.craveflow.entity.User;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.AddressMapper;
import com.craveflow.repository.AddressRepository;
import com.craveflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final AddressMapper addressMapper;

    public AddressService(AddressRepository addressRepository,
                          UserRepository userRepository,
                          AddressMapper addressMapper) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
        this.addressMapper = addressMapper;
    }

    @Transactional
    public AddressResponseDto addAddress(String userEmail, CreateAddressRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        boolean isFirstAddress = addressRepository.findByUserId(user.getId()).isEmpty();
        boolean shouldBeDefault = request.isDefault() || isFirstAddress;

        if (shouldBeDefault && !isFirstAddress) {
            unsetExistingDefaultAddress(user.getId());
        }

        Double lat = request.latitude() != null ? request.latitude() : 12.9716;
        Double lng = request.longitude() != null ? request.longitude() : 77.5946;

        Address address = Address.builder()
                .user(user)
                .label(request.label())
                .addressLine1(request.addressLine1())
                .addressLine2(request.addressLine2())
                .city(request.city())
                .state(request.state())
                .postalCode(request.postalCode())
                .latitude(lat)
                .longitude(lng)
                .isDefault(shouldBeDefault)
                .build();

        return addressMapper.toResponseDto(addressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public List<AddressResponseDto> getUserAddresses(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        return addressRepository.findByUserId(user.getId()).stream()
                .map(addressMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressResponseDto getAddressById(String userEmail, UUID addressId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        return addressMapper.toResponseDto(address);
    }

    @Transactional
    public AddressResponseDto updateAddress(String userEmail, UUID addressId, UpdateAddressRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        if (request.label() != null) address.setLabel(request.label());
        if (request.addressLine1() != null) address.setAddressLine1(request.addressLine1());
        if (request.addressLine2() != null) address.setAddressLine2(request.addressLine2());
        if (request.city() != null) address.setCity(request.city());
        if (request.state() != null) address.setState(request.state());
        if (request.postalCode() != null) address.setPostalCode(request.postalCode());
        if (request.latitude() != null) address.setLatitude(request.latitude());
        if (request.longitude() != null) address.setLongitude(request.longitude());

        if (request.isDefault() != null && request.isDefault() != address.isDefault()) {
            if (request.isDefault()) {
                unsetExistingDefaultAddress(user.getId());
            }
            address.setDefault(request.isDefault());
        }

        return addressMapper.toResponseDto(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(String userEmail, UUID addressId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        addressRepository.delete(address);

        if (address.isDefault()) {
            List<Address> remaining = addressRepository.findByUserId(user.getId());
            // Filter out the one we just deleted just in case it's in the list
            remaining = remaining.stream().filter(a -> !a.getId().equals(addressId)).toList();
            if (!remaining.isEmpty()) {
                Address newDefault = remaining.get(0);
                newDefault.setDefault(true);
                addressRepository.save(newDefault);
            }
        }
    }

    @Transactional
    public AddressResponseDto setDefaultAddress(String userEmail, UUID addressId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Address address = addressRepository.findByIdAndUserId(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        if (!address.isDefault()) {
            unsetExistingDefaultAddress(user.getId());
            address.setDefault(true);
            addressRepository.save(address);
        }

        return addressMapper.toResponseDto(address);
    }

    private void unsetExistingDefaultAddress(UUID userId) {
        Optional<Address> currentDefault = addressRepository.findByUserIdAndIsDefaultTrue(userId);
        currentDefault.ifPresent(addr -> {
            addr.setDefault(false);
            addressRepository.save(addr);
        });
    }
}
