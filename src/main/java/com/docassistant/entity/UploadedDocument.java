package com.docassistant.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "uploaded_documents")
public class UploadedDocument {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "conversation_id")
	private Long conversationId;
	private String filename;
	private int chunkCount;

	@Column(columnDefinition = "TEXT")
	private String chunkIds;
	private LocalDateTime createAt = LocalDateTime.now();

	public UploadedDocument() {
	}

	public UploadedDocument(Long conversationId, String filename, int chunkCount, String chunkIds) {
		this.conversationId = conversationId;
		this.filename = filename;
		this.chunkCount = chunkCount;
		this.chunkIds = chunkIds;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Long getConversationId() {
		return conversationId;
	}

	public void setConversationId(Long conversationId) {
		this.conversationId = conversationId;
	}

	public String getFilename() {
		return filename;
	}

	public void setFilename(String filename) {
		this.filename = filename;
	}

	public int getChunkCount() {
		return chunkCount;
	}

	public void setChunkCount(int chunkCount) {
		this.chunkCount = chunkCount;
	}

	public String getChunkIds() {
		return chunkIds;
	}

	public void setChunkIds(String chunkIds) {
		this.chunkIds = chunkIds;
	}

	public LocalDateTime getCreateAt() {
		return createAt;
	}

	public void setCreateAt(LocalDateTime createAt) {
		this.createAt = createAt;
	}

}
