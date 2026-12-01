package com.ftr.agents.config;

import org.springframework.ai.anthropic.AnthropicChatModel;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.anthropic.api.AnthropicApi;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SpringAiConfig {

    /**
     * Replaces the auto-configured chat model. Spring AI's defaults send temperature=0.8
     * and max_tokens=500; current Claude models reject sampling parameters with a 400 and
     * need far more output room because thinking counts against max_tokens. Building the
     * options here leaves temperature unset, so it is omitted from the request.
     */
    @Bean
    AnthropicChatModel anthropicChatModel(AnthropicApi anthropicApi,
                                          ToolCallingManager toolCallingManager,
                                          @Value("${ftr.llm.model}") String model,
                                          @Value("${ftr.llm.max-tokens}") int maxTokens) {
        return AnthropicChatModel.builder()
                .anthropicApi(anthropicApi)
                .defaultOptions(AnthropicChatOptions.builder().model(model).maxTokens(maxTokens).build())
                .toolCallingManager(toolCallingManager)
                .build();
    }
}
