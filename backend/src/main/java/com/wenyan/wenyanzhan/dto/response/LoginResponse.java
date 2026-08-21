package com.wenyan.wenyanzhan.dto.response;

import lombok.Data;

import java.io.Serializable;

@Data
public class LoginResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String token;

    private String accessToken;

    private String refreshToken;

    private Long expiresIn;

    private String tokenType;

    private Long userId;

    private Integer role;

    private String studentName;
}
