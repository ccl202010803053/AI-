package com.novadesk.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Upload upload = new Upload();
    private Llm llm = new Llm();
    private Retrieval retrieval = new Retrieval();

    @Data
    public static class Jwt {
        private String secret;
        private Long expireHours = 24L;
    }

    @Data
    public static class Upload {
        private String dir;
        private Boolean deduplicate = true;
    }

    @Data
    public static class Llm {
        private String provider;
        private String baseUrl;
        private String model;
        private String apiKey;
        private String chatPath;
    }

    @Data
    public static class Retrieval {
        private Integer topK = 4;
        private Integer historySize = 6;
        private Integer chunkSize = 220;
        private Integer chunkOverlap = 40;
    }
}
