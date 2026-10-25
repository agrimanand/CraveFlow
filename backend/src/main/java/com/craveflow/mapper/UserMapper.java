package com.craveflow.mapper;

import com.craveflow.dto.UserProfileResponseDto;
import com.craveflow.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserProfileResponseDto toUserProfileResponseDto(User user) {
        if (user == null) {
            return null;
        }
        return new UserProfileResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole() != null ? user.getRole().name() : null,
                user.getProfileImage()
        );
    }
}
