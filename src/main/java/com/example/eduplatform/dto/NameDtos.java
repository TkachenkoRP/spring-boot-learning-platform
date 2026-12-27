package com.example.eduplatform.dto;

import com.example.eduplatform.domain.Category;
import com.example.eduplatform.domain.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** DTO для простых справочников (категории и теги). */
public final class NameDtos {

    private NameDtos() {
    }

    public record Request(@NotBlank @Size(max = 100) String name) {
    }

    public record Response(Long id, String name) {

        public static Response from(Category c) {
            return new Response(c.getId(), c.getName());
        }

        public static Response from(Tag t) {
            return new Response(t.getId(), t.getName());
        }
    }
}
