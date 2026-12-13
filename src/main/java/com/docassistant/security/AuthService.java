package com.docassistant.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.docassistant.entity.AppUser;
import com.docassistant.entity.AuthToken;
import com.docassistant.repository.AppUserRepository;
import com.docassistant.repository.AuthTokenRepository;
import org.springframework.beans.factory.annotation.Value;

import jakarta.transaction.Transactional;

@Service
public class AuthService {

	private static final Duration TOKEN_TTL = Duration.ofDays(7);

	public record AuthResponse(String token, String username) {
	}

	private final AppUserRepository users;
	private final AuthTokenRepository tokens;
	private final PasswordEncoder encoder;
	private final SecureRandom random = new SecureRandom();
	
	@Value("${app.registration-code:}")
	private String registrationCode;

	public AuthService(AppUserRepository users, AuthTokenRepository tokens, PasswordEncoder encoder) {
		this.users = users;
		this.tokens = tokens;
		this.encoder = encoder;
	}

	@Transactional
	public AuthResponse register(String username, String password, String inviteCode) {
		if (!registrationCode.isBlank() && !registrationCode.equals(inviteCode)) {
	        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Invalid invite code");
	    }
		String name = normalize(username);
		validate(name, password);
		if (users.existsByUsername(name)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already taken");
		}
		AppUser user = users.save(new AppUser(name, encoder.encode(password)));
		return issueToken(user);
	}

	@Transactional
	public AuthResponse login(String username, String password) {
		String rawPassword = password == null ? "" : password;
		AppUser user = users.findByUsername(normalize(username))
				.filter(u -> encoder.matches(rawPassword, u.getPasswordHash())).orElseThrow(
						() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
		return issueToken(user);
	}
	
	@Transactional
	public void logout(String token) {
		if(token != null && !token.isBlank()) {
			tokens.deleteByTokenHash(token);
		}
	}
	
	@Transactional
	public Optional<AuthUser> authenticate(String token){
		if(token == null || token.isBlank()) {
			return Optional.empty();
		}
		
		return tokens.findByTokenHash(hash(token))
				.filter(t -> t.getExpriesAt().isAfter(LocalDateTime.now()))
				.flatMap(t -> users.findById(t.getUserId()))
				.map(u -> new AuthUser(u.getId(), u.getUsername()));
	}

	// ----- helpers ---------------

	private AuthResponse issueToken(AppUser user) {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

		tokens.save(new AuthToken(hash(token), user.getId(), LocalDateTime.now().plus(TOKEN_TTL)));
		return new AuthResponse(token, user.getUsername());
	}

	private String normalize(String username) {
		return username == null ? "" : username.trim().toLowerCase();
	}

	private void validate(String username, String password) {
		if (!username.matches("[a-z0-9_.-]{3,30}")) {
			throw bad("Username must be 3 to 30 characters: letters, numbers, dot, dash or underscore");
		}
		if (password == null || password.length() < 6 || password.length() > 72) {
			throw bad("Password must be 6 to 72 characters");
		}
	}

	private ResponseStatusException bad(String message) {
		return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
	}

	private String hash(String token) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
