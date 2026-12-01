package com.ftr.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class TransactionMcpServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(TransactionMcpServerApplication.class, args);
    }

    /** Every @Tool method on TransactionTools is published over MCP (SSE endpoint: /sse). */
    @Bean
    ToolCallbackProvider transactionToolCallbacks(TransactionTools tools) {
        return MethodToolCallbackProvider.builder().toolObjects(tools).build();
    }
}
