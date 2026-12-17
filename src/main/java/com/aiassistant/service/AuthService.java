package com.aiassistant.service;

import com.aiassistant.entity.User;
import com.aiassistant.repository.UserRepository;
import com.aiassistant.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    public Map<String, Object> register(String username, String password, String nickname) {
        if (username == null || username.length() < 3) throw new IllegalArgumentException("用户名至少 3 位");
        if (password == null || password.length() < 6) throw new IllegalArgumentException("密码至少 6 位");
        if (users.existsByUsername(username)) throw new IllegalArgumentException("用户名已存在");
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash(encoder.encode(password));
        u.setNickname(nickname != null && !nickname.isBlank() ? nickname : username);
        users.save(u);
        return tokenResponse(u);
    }

    public Map<String, Object> login(String username, String password) {
        User u = users.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException("用户名或密码错误"));
        if (!encoder.matches(password, u.getPasswordHash())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        return tokenResponse(u);
    }

    private Map<String, Object> tokenResponse(User u) {
        String token = jwt.generate(u.getId(), u.getUsername());
        return Map.of(
                "token", token,
                "user", Map.of(
                        "id", u.getId(),
                        "username", u.getUsername(),
                        "nickname", u.getNickname() == null ? u.getUsername() : u.getNickname()
                )
        );
    }
}
