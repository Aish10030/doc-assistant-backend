package com.docassistant.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.docassistant.entity.AuthToken;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long>{

	Optional<AuthToken> findByTokenHash(String tokenHash);
	
	void deleteByTokenHash(String tokenHash);
}
