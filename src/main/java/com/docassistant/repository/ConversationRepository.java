package com.docassistant.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.docassistant.entity.Conversation;

public interface ConversationRepository extends JpaRepository<Conversation, Long>{

	List<Conversation> findByUserIdOrderByIdDesc(Long userId);
	
	boolean existsByIdAndUserId(Long id, Long userId);
}
