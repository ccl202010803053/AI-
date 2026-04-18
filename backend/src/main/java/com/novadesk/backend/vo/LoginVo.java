package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LoginVo {

    private String token;
    private UserProfileVo user;
}
