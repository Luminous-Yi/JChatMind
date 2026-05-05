package com.kama.jchatmind.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestInterceptor;

import java.io.IOException;

@Slf4j
@Configuration
public class DeepSeekThinkingModeConfig {

    private static final String CHAT_COMPLETIONS_PATH = "/chat/completions";
    private static final String MODEL_FIELD = "model";
    private static final String THINKING_FIELD = "thinking";
    private static final String THINKING_TYPE_FIELD = "type";
    private static final String THINKING_DISABLED = "disabled";
    private static final String DEEPSEEK_V4_MODEL_PREFIX = "deepseek-v4-";

    @Bean
    public RestClientCustomizer deepSeekThinkingModeRestClientCustomizer(ObjectMapper objectMapper) {
        return builder -> builder.requestInterceptor(disableThinkingModeForDeepSeekV4(objectMapper));
    }

    private ClientHttpRequestInterceptor disableThinkingModeForDeepSeekV4(ObjectMapper objectMapper) {
        return (request, body, execution) -> {
            if (!isChatCompletionRequest(request)) {
                return execution.execute(request, body);
            }

            try {
                return execution.execute(request, bodyWithDisabledThinkingIfNeeded(body, objectMapper));
            } catch (IOException e) {
                log.warn("Failed to patch DeepSeek thinking mode request body, using original body", e);
                return execution.execute(request, body);
            }
        };
    }

    private boolean isChatCompletionRequest(HttpRequest request) {
        String path = request.getURI().getPath();
        return path != null && path.endsWith(CHAT_COMPLETIONS_PATH);
    }

    private byte[] bodyWithDisabledThinkingIfNeeded(byte[] body, ObjectMapper objectMapper) throws IOException {
        JsonNode jsonNode = objectMapper.readTree(body);
        if (!(jsonNode instanceof ObjectNode requestBody)) {
            return body;
        }

        String model = requestBody.path(MODEL_FIELD).asText("");
        if (!model.startsWith(DEEPSEEK_V4_MODEL_PREFIX) || requestBody.has(THINKING_FIELD)) {
            return body;
        }

        ObjectNode thinking = objectMapper.createObjectNode();
        thinking.put(THINKING_TYPE_FIELD, THINKING_DISABLED);
        requestBody.set(THINKING_FIELD, thinking);
        return objectMapper.writeValueAsBytes(requestBody);
    }
}
