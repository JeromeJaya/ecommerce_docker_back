package com.backend.eccomerce_backend.service;

import com.backend.eccomerce_backend.model.User;
import com.backend.eccomerce_backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    // check if email exists
    public boolean emailExists(String email) {
        return userRepository.findByEmail(email) != null;
    }

    // signup user
    public User signup(User user) {
        // hash password before saving
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return userRepository.save(user);
    }

    // signin user
    public User signin(String email, String rawPassword) {
        User user = userRepository.findByEmail(email);

        if (user != null && passwordEncoder.matches(rawPassword, user.getPassword())) {
            return user;
        }
        return null;
    }
}
