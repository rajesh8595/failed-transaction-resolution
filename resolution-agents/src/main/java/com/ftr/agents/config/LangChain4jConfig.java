package com.ftr.agents.config;

import com.ftr.agents.resolution.ResolutionAdvisor;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.anthropic.AnthropicChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LangChain4jConfig {

    /** No temperature is set on purpose: current Claude models reject sampling parameters. */
    @Bean
    ChatModel resolutionChatModel(@Value("${spring.ai.anthropic.api-key}") String apiKey,
                                  @Value("${ftr.llm.model}") String model,
                                  @Value("${ftr.llm.max-tokens}") int maxTokens) {
        return AnthropicChatModel.builder()
                .apiKey(apiKey)
                .modelName(model)
                .maxTokens(maxTokens)
                .timeout(Duration.ofMinutes(5))
                .build();
    }

    /** Runs in-process (ONNX), so embeddings need no API key and no network. 384 dimensions. */
    @Bean
    EmbeddingModel policyEmbeddingModel() {
        return new AllMiniLmL6V2EmbeddingModel();
    }

    /**
     * The policy table is rebuilt from the classpath documents on every start
     * (see PolicyIngestor), so the documents in the repo are the single source of truth.
     */
    @Bean
    EmbeddingStore<TextSegment> policyEmbeddingStore(EmbeddingModel embeddingModel,
                                                     @Value("${ftr.vector.host}") String host,
                                                     @Value("${ftr.vector.port}") int port,
                                                     @Value("${ftr.vector.database}") String database,
                                                     @Value("${ftr.vector.user}") String user,
                                                     @Value("${ftr.vector.password}") String password,
                                                     @Value("${ftr.vector.table}") String table) {
        return PgVectorEmbeddingStore.builder()
                .host(host)
                .port(port)
                .database(database)
                .user(user)
                .password(password)
                .table(table)
                .dimension(embeddingModel.dimension())
                .createTable(true)
                .dropTableFirst(true)
                .build();
    }

    @Bean
    ResolutionAdvisor resolutionAdvisor(ChatModel resolutionChatModel,
                                        EmbeddingStore<TextSegment> policyEmbeddingStore,
                                        EmbeddingModel policyEmbeddingModel) {
        return AiServices.builder(ResolutionAdvisor.class)
                .chatModel(resolutionChatModel)
                .contentRetriever(EmbeddingStoreContentRetriever.builder()
                        .embeddingStore(policyEmbeddingStore)
                        .embeddingModel(policyEmbeddingModel)
                        .maxResults(4)
                        .build())
                .build();
    }
}
