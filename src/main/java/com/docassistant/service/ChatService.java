package com.docassistant.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;

import com.docassistant.entity.ChatMessage;
import com.docassistant.repository.ChatMessageRepository;
import com.docassistant.repository.ConversationRepository;
import com.docassistant.repository.UploadedDocumentRepository;

import reactor.core.publisher.Flux;

@Service
public class ChatService {

	private static final String BASE_PROMPT = "You are a helpful assistant. Reply in the same language as the user's question.";
	private static final int TOP_K = 6;
	private static final double SIMILARITY_THRESHOLD = 0.5;

	private record Retrieval(String systemPrompt, List<String> sources) {
	}

	private final ChatClient chatClient;
	private final ChatMessageRepository messageRepository;
	private final ConversationRepository conversationRepository;
	private final VectorStore vectorStore;
	private final UploadedDocumentRepository documentRepository;

	public ChatService(ChatClient.Builder builder, ChatMemory chatMemory, ChatMessageRepository messageRepository,
			ConversationRepository conversationRepository, VectorStore vectorStore,
			UploadedDocumentRepository documentRepository) {
		this.chatClient = builder.defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build()).build();
		this.messageRepository = messageRepository;
		this.conversationRepository = conversationRepository;
		this.vectorStore = vectorStore;
		this.documentRepository = documentRepository;
	}

	public String chat(Long conversationId, String message) {
		saveUserMessage(conversationId, message);
		String memoryId = String.valueOf(conversationId);

		String reply = chatClient.prompt().system(retrieve(conversationId, message).systemPrompt()).user(message)
				.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, memoryId)).call().content();

		messageRepository.save(new ChatMessage(conversationId, "AI", reply));
		return reply;
	}

	public Flux<Map<String, Object>> chatStream(Long conversationId, String message) {
		saveUserMessage(conversationId, message);
		String memoryId = String.valueOf(conversationId);

		Retrieval retrieval = retrieve(conversationId, message);
		StringBuilder full = new StringBuilder();

		Flux<Map<String, Object>> text = chatClient.prompt().system(retrieval.systemPrompt()).user(message)
				.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, memoryId)).stream().content().doOnNext(full::append)
				.doOnComplete(() -> messageRepository.save(new ChatMessage(conversationId, "AI", full.toString())))
				.map(chunk -> Map.<String, Object>of("t", chunk));

		if (retrieval.sources().isEmpty()) {
			return text;
		}
		return text.concatWith(Flux.just(Map.<String, Object>of("sources", retrieval.sources())));
	}

	private void saveUserMessage(Long conversationId, String message) {
		messageRepository.save(new ChatMessage(conversationId, "USER", message));

		// First message becomes the conversation title
		conversationRepository.findById(conversationId).ifPresent(c -> {
			if ("New chat".equals(c.getTitle())) {
				c.setTitle(message.length() > 40 ? message.substring(0, 40) + "..." : message);
				conversationRepository.save(c);
			}
		});
	}

	private Retrieval retrieve(Long conversationId, String question) {
		// No PDF in this chat: skip the embedding call completely (saves quota and
		// time)
		if (!documentRepository.existsByConversationId(conversationId)) {
			return new Retrieval(BASE_PROMPT, List.of());
		}

		Filter.Expression onlyThisChat = new FilterExpressionBuilder()
				.eq("conversationId", String.valueOf(conversationId)).build();

		List<Document> docs = vectorStore.similaritySearch(SearchRequest.builder().query(question).topK(TOP_K)
				.similarityThreshold(SIMILARITY_THRESHOLD).filterExpression(onlyThisChat).build());

		if (docs.isEmpty()) {
			return new Retrieval(BASE_PROMPT, List.of());
		}

		String context = docs.stream().map(Document::getText).collect(Collectors.joining("\n---\n"));

		List<String> sources = docs.stream().map(d -> {
			Object file = d.getMetadata().get("source");
			Object page = d.getMetadata().get("page_number");
			return file + (page != null ? " (page " + page + ")" : "");
		}).distinct().toList();

		String prompt = BASE_PROMPT + "\n\nBelow is context taken from the uploaded PDF. "
				+ "If the question is about the PDF, answer using only this context. "
				+ "If the answer is not in the context, say: \"I could not find this information in the PDF.\" "
				+ "If the question is not about the PDF, answer normally." + "\n\nContext:\n" + context;

		return new Retrieval(prompt, sources);
	}
}