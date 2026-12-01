package com.ftr.agents.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/** Splits and embeds the policy documents under classpath:policies/ into pgvector at startup. */
@Component
public class PolicyIngestor implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PolicyIngestor.class);

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> store;

    public PolicyIngestor(EmbeddingModel embeddingModel, EmbeddingStore<TextSegment> store) {
        this.embeddingModel = embeddingModel;
        this.store = store;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        DocumentSplitter splitter = DocumentSplitters.recursive(700, 100);
        List<TextSegment> segments = new ArrayList<>();
        Resource[] resources = new PathMatchingResourcePatternResolver().getResources("classpath:policies/*.md");
        for (Resource resource : resources) {
            String text = resource.getContentAsString(StandardCharsets.UTF_8);
            segments.addAll(splitter.split(Document.from(text, Metadata.from("source", resource.getFilename()))));
        }
        if (segments.isEmpty()) {
            throw new IllegalStateException("No policy documents found under classpath:policies/");
        }
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();
        store.addAll(embeddings, segments);
        log.info("Indexed {} policy segments from {} documents", segments.size(), resources.length);
    }
}
