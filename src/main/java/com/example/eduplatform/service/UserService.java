package com.example.eduplatform.service;

import com.example.eduplatform.domain.Profile;
import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import com.example.eduplatform.dto.UserDtos;
import com.example.eduplatform.exception.BusinessRuleException;
import com.example.eduplatform.exception.DuplicateResourceException;
import com.example.eduplatform.repository.CourseRepository;
import com.example.eduplatform.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository users;
    private final CourseRepository courses;
    private final EntityLookup lookup;

    @Transactional
    public UserDtos.Response create(UserDtos.CreateRequest request) {
        ensureEmailFree(request.email(), null);
        User user = new User();
        user.setName(request.name());
        user.setEmail(request.email());
        user.setRole(request.role());
        if (request.profile() != null) {
            user.setProfile(toProfile(new Profile(), request.profile()));
        }
        return UserDtos.Response.from(users.save(user));
    }

    public UserDtos.Response get(Long id) {
        return UserDtos.Response.from(lookup.user(id));
    }

    public List<UserDtos.Response> list(Role role) {
        List<User> found = role == null ? users.findAllByOrderByIdAsc() : users.findByRoleOrderByIdAsc(role);
        return found.stream().map(UserDtos.Response::from).toList();
    }

    @Transactional
    public UserDtos.Response update(Long id, UserDtos.UpdateRequest request) {
        User user = lookup.user(id);
        ensureEmailFree(request.email(), user);
        user.setName(request.name());
        user.setEmail(request.email());
        user.setRole(request.role());
        return UserDtos.Response.from(user);
    }

    /** Создаёт профиль, если его не было, иначе обновляет существующий. */
    @Transactional
    public UserDtos.Response updateProfile(Long id, UserDtos.ProfileData data) {
        User user = lookup.user(id);
        Profile profile = user.getProfile();
        if (profile == null) {
            user.setProfile(toProfile(new Profile(), data));
        } else {
            toProfile(profile, data);
        }
        return UserDtos.Response.from(user);
    }

    @Transactional
    public void delete(Long id) {
        User user = lookup.user(id);
        if (courses.existsByTeacherId(id)) {
            throw new BusinessRuleException("User " + id + " teaches courses; reassign or delete them first");
        }
        users.delete(user);
    }

    private void ensureEmailFree(String email, User current) {
        users.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (current == null || !existing.getId().equals(current.getId())) {
                throw new DuplicateResourceException("User with email " + email + " already exists");
            }
        });
    }

    private Profile toProfile(Profile profile, UserDtos.ProfileData data) {
        profile.setBio(data.bio());
        profile.setAvatarUrl(data.avatarUrl());
        profile.setPhone(data.phone());
        return profile;
    }
}
