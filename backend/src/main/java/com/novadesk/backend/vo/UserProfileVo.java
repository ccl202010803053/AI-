package com.novadesk.backend.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserProfileVo {

    private Long id;
    private String account;
    private String name;
    private String role;
    private String avatar;
    private String team;
    private String bio;
    private String defaultModel;
    private String theme;
}
