package com.example.eduplatform.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI eduPlatformOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Edu Platform API")
                .description("Courses, enrollments, assignments and quizzes")
                .version("1.0.0"));
    }
}
