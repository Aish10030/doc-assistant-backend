package com.docassistant.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.docassistant.entity.ChatMessage;
import com.docassistant.entity.Conversation;
import com.docassistant.security.AuthUser;
import com.docassistant.service.ConversationAccess;
import com.docassistant.service.ConversationService;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

	private final ConversationService service;
	private final ConversationAccess access;

	public ConversationController(ConversationService service, ConversationAccess access) {
		this.service = service;
		this.access = access;
	}

	@GetMapping
	public List<Conversation> list(@AuthenticationPrincipal AuthUser user) {
		return service.list(user.id());
	}

	@PostMapping
	public Conversation create(@AuthenticationPrincipal AuthUser user) {
		return service.create(user.id());
	}

	@GetMapping("/{id}/messages")
	public List<ChatMessage> messages(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
		access.assertOwner(id, user.id());
		return service.messages(id);
	}

	@PatchMapping("/{id}")
	public Conversation rename(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
			@RequestBody Map<String, String> body) {
		access.assertOwner(id, user.id());
		return service.rename(id, body.get("title"));
	}

	@DeleteMapping("/{id}")
	public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
		access.assertOwner(id, user.id());
		service.delete(id);
	}
}