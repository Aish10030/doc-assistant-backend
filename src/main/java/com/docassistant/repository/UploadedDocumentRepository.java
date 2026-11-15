package com.docassistant.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.docassistant.entity.UploadedDocument;

public interface UploadedDocumentRepository extends JpaRepository<UploadedDocument, Long> {

	List<UploadedDocument> findByConversationIdOrderByIdDesc(Long conversationId);

	List<UploadedDocument> findByConversationId(Long conversationId);

	boolean existsByConversationId(Long conversationId);
}
