package com.docassistant.service;

import java.util.List;

import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.docassistant.entity.ChatMessage;
import com.docassistant.entity.Conversation;
import com.docassistant.repository.ChatMessageRepository;
import com.docassistant.repository.ConversationRepository;

@Service
public class ConversationService {

	private final ConversationRepository conversationRepository;
	private final ChatMessageRepository messageRepository;
	private final ChatMemory chatMemory;
	private final DocumentService documentService;

	public ConversationService(ConversationRepository conversationRepository, ChatMessageRepository messageRepository,
			ChatMemory chatMemory, DocumentService documentService) {
		this.conversationRepository = conversationRepository;
		this.messageRepository = messageRepository;
		this.chatMemory = chatMemory;
		this.documentService = documentService;
	}

	public List<Conversation> list(Long userId) {
		return conversationRepository.findByUserIdOrderByIdDesc(userId);
	}

	public Conversation create(Long userId) {
		return conversationRepository.save(new Conversation(userId, "New chat"));
	}

	public List<ChatMessage> messages(Long conversationId) {
		return messageRepository.findByConversationIdOrderByIdAsc(conversationId);
	}

	public Conversation rename(Long id, String title) {
		String clean = title == null ? "" : title.trim();
		if (clean.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title cannot be empty");
		}
		if (clean.length() > 100) {
			clean = clean.substring(0, 100);
		}

		Conversation conversation = conversationRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chat not found"));
		conversation.setTitle(clean);
		return conversationRepository.save(conversation);
	}

	@Transactional
	public void delete(Long conversationId) {
		documentService.deleteByConversationId(conversationId);
		messageRepository.deleteByconversationId(conversationId);
		conversationRepository.deleteById(conversationId);
		chatMemory.clear(String.valueOf(conversationId));
	}
}