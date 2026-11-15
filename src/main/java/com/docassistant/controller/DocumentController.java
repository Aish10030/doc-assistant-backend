package com.docassistant.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.docassistant.entity.UploadedDocument;
import com.docassistant.security.AuthUser;
import com.docassistant.service.ConversationAccess;
import com.docassistant.service.DocumentService;

@RestController
@RequestMapping("/api/docs")
public class DocumentController {

	public record DocInfo(Long id, String filename, int chunkCount) {
		static DocInfo from(UploadedDocument d) {
			return new DocInfo(d.getId(), d.getFilename(), d.getChunkCount());
		}
	}

	private final DocumentService documentService;
	private final ConversationAccess access;

	public DocumentController(DocumentService documentService, ConversationAccess access) {
		this.documentService = documentService;
		this.access = access;
	}

	@PostMapping("/upload")
	public ResponseEntity<?> upload(@AuthenticationPrincipal AuthUser user, @RequestParam("file") MultipartFile file,
			@RequestParam Long conversationId) throws IOException {
		access.assertOwner(conversationId, user.id());
		try {
			return ResponseEntity.ok(DocInfo.from(documentService.ingest(file, conversationId)));
		} catch (IllegalArgumentException e) {
			return ResponseEntity.badRequest().body(e.getMessage());
		}
	}

	@GetMapping
	public List<DocInfo> list(@AuthenticationPrincipal AuthUser user, @RequestParam Long conversationId) {
		access.assertOwner(conversationId, user.id());
		return documentService.list(conversationId).stream().map(DocInfo::from).toList();
	}

	@DeleteMapping("/{id}")
	public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
		UploadedDocument doc = documentService.require(id);
		access.assertOwner(doc.getConversationId(), user.id());
		documentService.delete(id);
	}
}