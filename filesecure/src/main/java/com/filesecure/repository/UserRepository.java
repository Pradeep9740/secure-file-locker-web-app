package com.filesecure.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.filesecure.model.User;

public interface UserRepository extends JpaRepository<User, Long> {
    User findByUsername(String username);
}
