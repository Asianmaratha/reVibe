package com.revibe.mapper;

import com.revibe.dto.AuthDtos.UserResponse;
import com.revibe.entity.User;

/** Never put passwordHash in a response. This mapper is the only way a User becomes JSON. */
public final class UserMapper {

    private UserMapper() {
    }

    public static UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(), u.getPhone(), u.getCity(),
                u.getAvatarUrl(), u.getCreatedAt());
    }
}
