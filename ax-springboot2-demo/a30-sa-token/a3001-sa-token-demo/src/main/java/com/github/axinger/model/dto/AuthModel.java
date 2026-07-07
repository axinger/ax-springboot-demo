package com.github.axinger.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;


@Data
@AllArgsConstructor
public class AuthModel {

    @Data
    public static class LoginDTO {
        private String username;
        private String password;
    }
}
