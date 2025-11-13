package com.filesecure.repository;

import com.filesecure.model.LoginActivity;
import com.filesecure.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LoginActivityRepository extends JpaRepository<LoginActivity, Long> {
    Optional<LoginActivity> findByUserAndDeviceFingerprint(User user, String deviceFingerprint);
}