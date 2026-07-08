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
        /** plus-ui OAuth2 clientId（向后兼容，非必传） */
        private String clientId;
        /** plus-ui OAuth2 grantType（默认 password） */
        private String grantType;
    }
}
