
package com.example.tomatolive.service;

import com.example.tomatolive.dto.RegisterRequest;
import com.example.tomatolive.dto.RegisterResponse;
import com.example.tomatolive.entity.AppUser;
import com.example.tomatolive.entity.Rider;
import com.example.tomatolive.entity.Role;
import com.example.tomatolive.exception.EmailAlreadyExistsException;
import com.example.tomatolive.repository.AppUserRepository;
import com.example.tomatolive.repository.RiderRepository;
import com.example.tomatolive.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.example.tomatolive.dto.LoginRequest;
import com.example.tomatolive.dto.LoginResponse;
import com.example.tomatolive.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import java.time.Duration;

@Service
public class AuthService {
    private final JwtService jwtService;
    private final AppUserRepository appUserRepository;
    private final RiderRepository riderRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository appUserRepository,
                       RiderRepository riderRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.appUserRepository = appUserRepository;
        this.riderRepository = riderRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        if (request.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin registration is not allowed"
            );
        }

        String email = request.getEmail().trim().toLowerCase();

        if (appUserRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("Email already registered");
        }

        AppUser user = new AppUser();
        user.setName(request.getName());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setLat(request.getLat());
        user.setLng(request.getLng());

        AppUser savedUser;

        try {
            savedUser = appUserRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new EmailAlreadyExistsException("Email already registered");
        }

        if (request.getRole() == Role.RIDER) {
            Rider rider = new Rider();
            rider.setId(savedUser.getId());
            rider.setCapacity(
                    request.getCapacity() == null ? 2 : request.getCapacity()
            );
            rider.setActiveLoad(0);
            riderRepository.save(rider);
        }

        return new RegisterResponse(savedUser.getId(), savedUser.getRole());
    }
    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        AppUser user = appUserRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException("Invalid email or password"));

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.issue(
                user.getId(),
                user.getRole(),
                Duration.ofHours(12)
        );

        return new LoginResponse(
                token,
                user.getId(),
                user.getRole()
        );
    }
}

