package com.docassistant.controller;

import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.docassistant.security.AuthUser;
import com.docassistant.service.ChatService;
import com.docassistant.service.ConversationAccess;

import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/ai")
public class ChatController {

	private final ChatService chatService;
	private final ConversationAccess access;

	public ChatController(ChatService chatService, ConversationAccess access) {
		this.chatService = chatService;
		this.access = access;
	}

	@GetMapping("/chat")
	public String chat(@AuthenticationPrincipal AuthUser user, @RequestParam Long conversationId,
			@RequestParam String message) {
		access.assertOwner(conversationId, user.id());
		return chatService.chat(conversationId, message);
	}

	@GetMapping(value = "/chat/stream", produces = "text/event-stream")
	public Flux<Map<String, Object>> chatStream(@AuthenticationPrincipal AuthUser user,
			@RequestParam Long conversationId, @RequestParam String message) {
		access.assertOwner(conversationId, user.id());
		return chatService.chatStream(conversationId, message);
	}
}