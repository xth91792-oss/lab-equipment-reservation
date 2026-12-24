package com.lab.reservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

public class AuthDto {

    @Data
    public static class RegisterRequest {
        @NotBlank(message = "账号不能为空")
        @Size(min = 3, max = 50, message = "账号长度 3-50")
        private String username;
        @NotBlank(message = "密码不能为空")
        @Size(min = 6, max = 32, message = "密码长度 6-32")
        private String password;
        @NotBlank(message = "姓名不能为空")
        private String realName;
        /** STUDENT / TEACHER，ADMIN 不允许自助注册 */
        private String role;
        private String phone;
        private String college;
    }

    @Data
    public static class LoginRequest {
        @NotBlank(message = "账号不能为空")
        private String username;
        @NotBlank(message = "密码不能为空")
        private String password;
    }

    @Data
    public static class LoginResponse {
        private String token;
        private Long userId;
        private String username;
        private String realName;
        private String role;
        private Integer creditScore;

        public LoginResponse(String token, Long userId, String username,
                             String realName, String role, Integer creditScore) {
            this.token = token;
            this.userId = userId;
            this.username = username;
            this.realName = realName;
            this.role = role;
            this.creditScore = creditScore;
        }
    }
}
