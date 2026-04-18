package com.novadesk.backend.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {

    private String name;
    private String role;
    private String avatar;
    private String team;
    private String bio;
    private String defaultModel;
    private String theme;
}
