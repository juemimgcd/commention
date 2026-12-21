package com.hmdp.utils;

import com.hmdp.dto.UserDTO;

public final class UserHolder {
    private UserHolder() {}

    private static final ThreadLocal<UserDTO> CURRENT = new ThreadLocal<>();

    public static void saveUser(UserDTO user) {
        CURRENT.set(user);
    }

    public static UserDTO getUser() {
        return CURRENT.get();
    }

    public static void removeUser() {
        CURRENT.remove();
    }
}