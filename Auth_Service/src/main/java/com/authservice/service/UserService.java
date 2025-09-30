package com.authservice.service;






import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.authservice.dto.RegisterRequest;
import com.authservice.entity.Role;
import com.authservice.entity.User;
import com.authservice.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository repo;
    private final PasswordEncoder encoder;

    public UserService(UserRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }

    public User register(RegisterRequest req) {
        if (repo.findByEmail(req.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already exists");
        }
        User u = User.builder()
        		.name(req.getName())
                .email(req.getEmail())
                .password(encoder.encode(req.getPassword()))
                .role(Role.USER) // 🔒 Always USER
                .build();
        return repo.save(u);
    }

    public User validateCredentials(String email, String rawPassword) {
        return repo.findByEmail(email)
                .filter(u -> encoder.matches(rawPassword, u.getPassword()))
                .orElse(null);
    }

	public User findById(long long1) {
		// TODO Auto-generated method stub
		return null;
	}
}
