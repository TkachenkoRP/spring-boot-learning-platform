package com.example.eduplatform.web;

import com.example.eduplatform.domain.Role;
import com.example.eduplatform.dto.UserDtos;
import com.example.eduplatform.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDtos.Response create(@Valid @RequestBody UserDtos.CreateRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<UserDtos.Response> list(@RequestParam(required = false) Role role) {
        return service.list(role);
    }

    @GetMapping("/{id}")
    public UserDtos.Response get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public UserDtos.Response update(@PathVariable Long id, @Valid @RequestBody UserDtos.UpdateRequest request) {
        return service.update(id, request);
    }

    @PutMapping("/{id}/profile")
    public UserDtos.Response updateProfile(@PathVariable Long id, @Valid @RequestBody UserDtos.ProfileData profile) {
        return service.updateProfile(id, profile);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
