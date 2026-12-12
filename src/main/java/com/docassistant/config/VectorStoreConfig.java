package com.docassistant.config;

import java.io.File;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;


@Configuration
public class VectorStoreConfig {

	public static final File STORE_FILE = new File("vectorstore.json");
	
	// Local development: embeddings are kept in a JSON file
	@Bean
	@Profile("!prod")
	public VectorStore localVectorStore(EmbeddingModel embeddingModel) {
		SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
		if(STORE_FILE.exists()) {
			store.load(STORE_FILE);
		}
		return store;
	}
	
	// Production: embeddings are kept in Postgres (pgvector)
	@Bean
	@Profile("prod")
	public VectorStore pgVectorStore(JdbcTemplate jdbcTemplate, EmbeddingModel embeddingModel) {
		return PgVectorStore.builder(jdbcTemplate, embeddingModel)
				.distanceType(PgVectorStore.PgDistanceType.COSINE_DISTANCE)
				.indexType(PgVectorStore.PgIndexType.NONE)
				.initializeSchema(true).build();
	}
}
