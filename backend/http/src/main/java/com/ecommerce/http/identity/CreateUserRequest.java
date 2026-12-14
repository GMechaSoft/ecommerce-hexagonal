package com.ecommerce.http.identity;

import com.ecommerce.domain.identity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

record CreateUserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull Role role) {

    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + ", role=" + role + ", password=****]";
    }
}
