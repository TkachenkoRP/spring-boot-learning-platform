package com.example.eduplatform.repository;

import com.example.eduplatform.domain.Role;
import com.example.eduplatform.domain.User;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByRoleOrderByIdAsc(Role role);

    List<User> findAllByOrderByIdAsc();
}
