package com.craveflow.service;

import com.craveflow.dto.DeliveryPartnerResponseDto;
import com.craveflow.dto.RegisterDeliveryPartnerRequest;
import com.craveflow.dto.UpdateDeliveryPartnerStatusRequest;
import com.craveflow.entity.DeliveryPartner;
import com.craveflow.entity.User;
import com.craveflow.enums.Role;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.DeliveryPartnerMapper;
import com.craveflow.repository.DeliveryPartnerRepository;
import com.craveflow.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryPartnerService {

    private final DeliveryPartnerRepository deliveryPartnerRepository;
    private final UserRepository userRepository;
    private final DeliveryPartnerMapper deliveryPartnerMapper;
    private final PasswordEncoder passwordEncoder;

    public DeliveryPartnerService(DeliveryPartnerRepository deliveryPartnerRepository,
                                  UserRepository userRepository,
                                  DeliveryPartnerMapper deliveryPartnerMapper,
                                  PasswordEncoder passwordEncoder) {
        this.deliveryPartnerRepository = deliveryPartnerRepository;
        this.userRepository = userRepository;
        this.deliveryPartnerMapper = deliveryPartnerMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public DeliveryPartnerResponseDto registerDeliveryPartner(RegisterDeliveryPartnerRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("An account with this email already exists.");
        }
        if (userRepository.existsByPhone(request.phone())) {
            throw new BadRequestException("An account with this phone number already exists.");
        }

        User user = User.builder()
                .name(request.name())
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .role(Role.DELIVERY_PARTNER)
                .build();
        user = userRepository.save(user);

        DeliveryPartner partner = DeliveryPartner.builder()
                .user(user)
                .vehicleType(request.vehicleType())
                .vehicleNumber(request.vehicleNumber())
                .build();
        partner = deliveryPartnerRepository.save(partner);

        return deliveryPartnerMapper.toResponseDto(partner);
    }

    @Transactional(readOnly = true)
    public DeliveryPartnerResponseDto getMyProfile(String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        DeliveryPartner partner = deliveryPartnerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner profile not found"));

        return deliveryPartnerMapper.toResponseDto(partner);
    }

    @Transactional
    public DeliveryPartnerResponseDto updateMyStatus(String userEmail, UpdateDeliveryPartnerStatusRequest request) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        DeliveryPartner partner = deliveryPartnerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Delivery partner profile not found"));

        if (request.isOnline() != null) {
            partner.setOnline(request.isOnline());
        }
        if (request.isAvailable() != null) {
            partner.setAvailable(request.isAvailable());
        }
        if (request.currentLatitude() != null) {
            partner.setCurrentLatitude(request.currentLatitude());
        }
        if (request.currentLongitude() != null) {
            partner.setCurrentLongitude(request.currentLongitude());
        }

        partner = deliveryPartnerRepository.save(partner);

        return deliveryPartnerMapper.toResponseDto(partner);
    }
}
