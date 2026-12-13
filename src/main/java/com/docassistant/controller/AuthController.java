package com.docassistant.controller;

import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.docassistant.security.AuthService;
import com.docassistant.security.AuthService.AuthResponse;
import com.docassistant.security.AuthUser;


@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}
	
	@PostMapping("/register")
	public AuthResponse register(@RequestBody Map<String, String> body) {
	    return authService.register(body.get("username"), body.get("password"), body.get("inviteCode"));
	}
	
	@PostMapping("/login")
	public AuthResponse login(@RequestBody Map<String, String> body) {
        return authService.login(body.get("username"), body.get("password"));
    }
	
	@PostMapping("/logout")
    public void logout(@RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String header) {
        if (header != null && header.startsWith("Bearer ")) {
            authService.logout(header.substring(7).trim());
        }
    }

    @GetMapping("/me")
    public AuthUser me(@AuthenticationPrincipal AuthUser user) {
        return user;
    }
}
