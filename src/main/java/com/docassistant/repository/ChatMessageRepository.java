package com.docassistant.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.docassistant.entity.ChatMessage;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long>{

	List<ChatMessage> findByConversationIdOrderByIdAsc(Long conversationId);
	
	void deleteByconversationId(Long conversationId);
}
