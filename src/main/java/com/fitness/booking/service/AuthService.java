package com.fitness.booking.service;

import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.User;
import com.fitness.booking.repository.UserRepository;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Stateless authentication and user registration service using BCrypt (cost 12).
 */
@Stateless
public class AuthService {

    private static final int BCRYPT_COST = 12;

    @Inject
    private UserRepository userRepository;

    public AuthService() {
    }

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.length() < 8) {
            throw BusinessException.validation("Password must be at least 8 characters long.");
        }
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_COST));
    }

    public boolean verifyPassword(String plainPassword, String passwordHash) {
        if (plainPassword == null || passwordHash == null || passwordHash.isBlank()) {
            return false;
        }
        return BCrypt.checkpw(plainPassword, passwordHash);
    }

    public User authenticate(String email, String plainPassword) {
        if (email == null || email.isBlank() || plainPassword == null || plainPassword.isBlank()) {
            throw BusinessException.unauthorized("Email and password are required.");
        }
        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() -> BusinessException.unauthorized("Invalid email or password."));
        if (!verifyPassword(plainPassword, user.getPasswordHash())) {
            throw BusinessException.unauthorized("Invalid email or password.");
        }
        return user;
    }

    @Transactional
    public User registerMember(String email, String plainPassword, String fullName) {
        if (email == null || !email.contains("@") || email.isBlank()) {
            throw BusinessException.validation("A valid email address is required.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw BusinessException.validation("Full name is required.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.findByEmail(normalizedEmail).isPresent()) {
            throw BusinessException.conflict("An account with this email already exists.");
        }
        String hash = hashPassword(plainPassword);
        User member = new User(normalizedEmail, hash, fullName.trim(), Role.MEMBER);
        return userRepository.save(member);
    }

    public User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> BusinessException.notFound("User not found."));
    }
}
