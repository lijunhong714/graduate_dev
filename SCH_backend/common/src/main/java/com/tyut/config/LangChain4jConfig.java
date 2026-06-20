package com.tyut.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class LangChain4jConfig {

    @Value("${tyut.deepseek.api-key}")
    private String apiKey;

    @Value("${tyut.deepseek.base-url:https://api.deepseek.com}")
    private String baseUrl;

    @Value("${tyut.deepseek.model-name:deepseek-chat}")
    private String modelName;

    @Value("${tyut.deepseek.temperature:0.7}")
    private Double temperature;

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        // 清理 API Key 中的换行符和空白字符，防止 HTTP 请求头注入
        String cleanApiKey = apiKey != null ? apiKey.trim().replaceAll("[\\n\\r\\t]", "") : "";

        return OpenAiChatModel.builder()
                .apiKey(cleanApiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(temperature)
                .build();
    }
}
