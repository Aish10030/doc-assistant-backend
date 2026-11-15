package com.docassistant.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.docassistant.repository.ConversationRepository;

@Component
public class ConversationAccess {

	private final ConversationRepository repository;

	public ConversationAccess(ConversationRepository repository) {
		this.repository = repository;
	}

	public void assertOwner(Long conserationId, Long userId) {
		if (!repository.existsByIdAndUserId(conserationId, userId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Chat not found");
		}
	}
}
