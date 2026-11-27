package com.craveflow.service;

import com.craveflow.dto.AddressResponseDto;
import com.craveflow.dto.CreateAddressRequest;
import com.craveflow.dto.UpdateAddressRequest;
import com.craveflow.entity.Address;
import com.craveflow.entity.User;
import com.craveflow.exception.BadRequestException;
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

    public static final String SHAHBAD_CITY = "Shahbad Markanda";
    public static final String SHAHBAD_STATE = "Haryana";
    public static final String SHAHBAD_PINCODE = "136135";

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

    private String sanitizeAddressLine(String line) {
        if (line == null) return null;
        return line.replaceAll("(?i)\\s*,?\\s*bengaluru", "")
                   .replaceAll("(?i)\\s*,?\\s*bangalore", "")
                   .replaceAll("(?i)\\s*,?\\s*ambala", "")
                   .trim();
    }

    private String sanitizeCity(String city) {
        if (city == null || city.isBlank() ||
                city.toLowerCase().contains("bangalore") ||
                city.toLowerCase().contains("bengaluru") ||
                city.toLowerCase().contains("ambala")) {
            return SHAHBAD_CITY;
        }
        return city.trim();
    }

    private String sanitizeState(String state) {
        if (state == null || state.isBlank() ||
                state.toLowerCase().contains("karnataka")) {
            return SHAHBAD_STATE;
        }
        return state.trim();
    }

    private String sanitizePostalCode(String postalCode) {
        if (postalCode == null || postalCode.isBlank() ||
                postalCode.startsWith("560")) {
            return SHAHBAD_PINCODE;
        }
        return postalCode.trim();
    }

    @Transactional
    public AddressResponseDto addAddress(String userEmail, CreateAddressRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        List<Address> activeAddresses = addressRepository.findByUserIdAndIsDeletedFalse(user.getId());
        boolean isFirstAddress = activeAddresses.isEmpty();
        boolean shouldBeDefault = request.isDefault() || isFirstAddress;

        if (shouldBeDefault && !isFirstAddress) {
            unsetExistingDefaultAddress(user.getId());
        }

        Double lat = request.latitude() != null ? request.latitude() : 30.1708;
        Double lng = request.longitude() != null ? request.longitude() : 76.8711;

        String line1 = sanitizeAddressLine(request.addressLine1());
        String line2 = sanitizeAddressLine(request.addressLine2());
        String city = sanitizeCity(request.city());
        String state = sanitizeState(request.state());
        String postalCode = sanitizePostalCode(request.postalCode());

        Address address = Address.builder()
                .user(user)
                .label(request.label() != null && !request.label().isBlank() ? request.label().trim() : "Home")
                .addressLine1(line1)
                .addressLine2(line2)
                .city(city)
                .state(state)
                .postalCode(postalCode)
                .latitude(lat)
                .longitude(lng)
                .isDefault(shouldBeDefault)
                .isDeleted(false)
                .build();

        return addressMapper.toResponseDto(addressRepository.save(address));
    }

    @Transactional(readOnly = true)
    public List<AddressResponseDto> getUserAddresses(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        return addressRepository.findByUserIdAndIsDeletedFalse(user.getId()).stream()
                .map(addressMapper::toResponseDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public AddressResponseDto getAddressById(String userEmail, UUID addressId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Address address = addressRepository.findByIdAndUserIdAndIsDeletedFalse(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        return addressMapper.toResponseDto(address);
    }

    @Transactional
    public AddressResponseDto updateAddress(String userEmail, UUID addressId, UpdateAddressRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Address address = addressRepository.findByIdAndUserIdAndIsDeletedFalse(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        if (request.label() != null) address.setLabel(request.label().trim());
        if (request.addressLine1() != null) address.setAddressLine1(sanitizeAddressLine(request.addressLine1()));
        if (request.addressLine2() != null) address.setAddressLine2(sanitizeAddressLine(request.addressLine2()));
        if (request.city() != null) address.setCity(sanitizeCity(request.city()));
        if (request.state() != null) address.setState(sanitizeState(request.state()));
        if (request.postalCode() != null) address.setPostalCode(sanitizePostalCode(request.postalCode()));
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

        Address address = addressRepository.findByIdAndUserIdAndIsDeletedFalse(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        List<Address> active = addressRepository.findByUserIdAndIsDeletedFalse(user.getId());
        if (active.size() <= 1) {
            throw new BadRequestException("Cannot delete your only saved address. Please add another address first.");
        }

        boolean wasDefault = address.isDefault();
        address.setDeleted(true);
        address.setDefault(false);
        addressRepository.save(address);

        if (wasDefault) {
            active.stream()
                    .filter(a -> !a.getId().equals(addressId))
                    .findFirst()
                    .ifPresent(newDefault -> {
                        newDefault.setDefault(true);
                        addressRepository.save(newDefault);
                    });
        }
    }

    @Transactional
    public AddressResponseDto setDefaultAddress(String userEmail, UUID addressId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", userEmail));

        Address address = addressRepository.findByIdAndUserIdAndIsDeletedFalse(addressId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", "id", addressId));

        if (!address.isDefault()) {
            unsetExistingDefaultAddress(user.getId());
            address.setDefault(true);
            addressRepository.save(address);
        }

        return addressMapper.toResponseDto(address);
    }

    private void unsetExistingDefaultAddress(UUID userId) {
        Optional<Address> currentDefault = addressRepository.findByUserIdAndIsDefaultTrueAndIsDeletedFalse(userId);
        currentDefault.ifPresent(addr -> {
            addr.setDefault(false);
            addressRepository.save(addr);
        });
    }
}
