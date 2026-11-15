package com.docassistant.config;

import java.io.File;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class VectorStoreConfig {

	public static final File STORE_FILE = new File("vectorstore.json");
	
	@Bean
	public SimpleVectorStore vectoStore(EmbeddingModel embeddingModel) {
		SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
		if(STORE_FILE.exists()) {
			store.load(STORE_FILE);
		}
		return store;
	}
}
