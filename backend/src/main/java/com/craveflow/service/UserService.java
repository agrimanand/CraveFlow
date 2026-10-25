package com.craveflow.service;

import com.craveflow.dto.UpdateUserProfileRequest;
import com.craveflow.dto.UserProfileResponseDto;
import com.craveflow.entity.User;
import com.craveflow.exception.BadRequestException;
import com.craveflow.exception.ResourceNotFoundException;
import com.craveflow.mapper.UserMapper;
import com.craveflow.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository, UserMapper userMapper) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public UserProfileResponseDto getUserProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toUserProfileResponseDto(user);
    }

    @Transactional
    public UserProfileResponseDto updateUserProfile(String email, UpdateUserProfileRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request.phone() != null && !request.phone().isBlank() && !request.phone().equals(user.getPhone())) {
            if (userRepository.existsByPhone(request.phone())) {
                throw new BadRequestException("Phone number is already associated with another account.");
            }
            user.setPhone(request.phone());
        } else if (request.phone() != null && request.phone().isBlank()) {
            user.setPhone(null);
        }

        if (request.name() != null && !request.name().isBlank()) {
            user.setName(request.name());
        }

        if (request.profileImage() != null) {
            if (request.profileImage().isBlank()) {
                user.setProfileImage(null);
            } else {
                user.setProfileImage(request.profileImage());
            }
        }

        user = userRepository.save(user);

        return userMapper.toUserProfileResponseDto(user);
    }
}
