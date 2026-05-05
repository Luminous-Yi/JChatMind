package com.kama.jchatmind.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ChatClientRegistry {

    private final Map<String, ChatClient> chatClients;

    public ChatClientRegistry(Map<String, ChatClient> chatClients) {
        this.chatClients = chatClients;
    }

    public ChatClient get(String key) {
        ChatClient client = chatClients.get(key);
        if (client != null) {
            return client;
        }
        
        // 处理向后兼容：旧模型名称映射到新模型名称
        String mappedKey = mapLegacyModelName(key);
        if (!mappedKey.equals(key)) {
            client = chatClients.get(mappedKey);
            if (client != null) {
                return client;
            }
        }
        
        return null;
    }
    
    /**
     * 将旧的模型名称映射到新的模型名称
     */
    private String mapLegacyModelName(String modelName) {
        switch (modelName) {
            case "deepseek-chat":
                return "deepseek-v4-flash";
            case "glm-4.6":
                return "glm-4.7";
            default:
                return modelName;
        }
    }
}
