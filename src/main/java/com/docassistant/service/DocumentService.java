package com.docassistant.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.docassistant.config.VectorStoreConfig;
import com.docassistant.entity.UploadedDocument;
import com.docassistant.repository.UploadedDocumentRepository;

import jakarta.transaction.Transactional;

@Service
public class DocumentService {

	private final VectorStore vectorStore;
	private final UploadedDocumentRepository repository;

	public DocumentService(VectorStore vectorStore, UploadedDocumentRepository repository) {
		this.vectorStore = vectorStore;
		this.repository = repository;
	}

	public UploadedDocument ingest(MultipartFile file, Long ConversationId) throws IOException {
		Path tmp = Files.createTempFile("upload-", ".pdf");
		try {
			file.transferTo(tmp);

			var reader = new PagePdfDocumentReader(new FileSystemResource(tmp));
			List<Document> pages = reader.read();

			List<Document> chunks = TokenTextSplitter.builder().build().split(pages);
			if (chunks.isEmpty()) {
				throw new IllegalArgumentException(
						"No readable text found in this PDF. It may be a scanned or image0based PDF.");
			}

			chunks.forEach(c -> {
				c.getMetadata().put("source", file.getOriginalFilename());
				// String, so the filter comparison is safe after the store is reloaded from
				// file
				c.getMetadata().put("conversationId", String.valueOf(ConversationId));
			});

			vectorStore.add(chunks);
			persistIfLocal();

			String ids = chunks.stream().map(Document::getId).collect(Collectors.joining(","));
			return repository
					.save(new UploadedDocument(ConversationId, file.getOriginalFilename(), chunks.size(), ids));

		} finally {
			Files.deleteIfExists(tmp);
		}
	}

	public List<UploadedDocument> list(Long conversationId) {
		return repository.findByConversationIdOrderByIdDesc(conversationId);
	}

	@Transactional
	public void delete(Long id) {
		repository.findById(id).ifPresent(doc -> {
			removeChunks(doc);
			repository.delete(doc);
		});
	}

	@Transactional
	public void deleteByConversationId(Long conversationId) {
		repository.findByConversationId(conversationId).forEach(doc -> {
			removeChunks(doc);
			repository.delete(doc);
		});
	}

	private void removeChunks(UploadedDocument doc) {
		List<String> ids = Arrays.asList(doc.getChunkIds().split(","));
		vectorStore.delete(ids);
		persistIfLocal();
	}

	public UploadedDocument require(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
	}
	
	private void persistIfLocal() {
		if(vectorStore instanceof SimpleVectorStore simple) {
			simple.save(VectorStoreConfig.STORE_FILE);
		}
	}
}
