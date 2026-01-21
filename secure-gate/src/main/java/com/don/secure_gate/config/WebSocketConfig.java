package com.don.secure_gate.config; // 記得改成您新專案的 package

import org.springframework.beans.factory.annotation.Value; // 1. 新增這個 import
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.converter.DefaultContentTypeResolver;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.converter.MessageConverter;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

import java.util.List;

@Configuration
@EnableWebSocketMessageBroker
// 這裡的意思是：只有當 application.yml 裡 websocket.isEnable = true 時，這個設定檔才會生效
// matchIfMissing = false 代表如果沒寫這行設定，預設是不啟動 WebSocket 的
@ConditionalOnProperty(value = "websocket.isEnable", matchIfMissing = false, havingValue = "true")
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    // 2. 使用 Spring 原生方式讀取設定值
    // :true 代表如果設定檔沒寫，預設值為 true (但因為上面有 ConditionalOnProperty，其實這裡一定是 true)
    @Value("${websocket.isEnable:true}")
    private boolean isWebSocketEnable;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 註冊一個給 Client 連至 WebSocket Server 的節點
        registry.addEndpoint("/websocket")
                .setAllowedOriginPatterns("*") // 解決跨域問題
                .withSockJS()
                // 3. 把原本的 SpringUtil.getProperty(...) 改成使用上面的變數
                .setWebSocketEnabled(isWebSocketEnable);
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registry) {
        registry.setMessageSizeLimit(10000000);
        registry.setSendTimeLimit(20 * 10000);
        registry.setSendBufferSizeLimit(3 * 512 * 1024);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 1/9補上topic
        config.enableSimpleBroker("/seal", "/ocsi", "/topic"); // 您的新專案可能只需要 /topic
        config.setApplicationDestinationPrefixes("/app");
    }

    // 4. Jackson Converter 設定保留即可，這是處理 JSON 用的
    @Override
    public boolean configureMessageConverters(List<MessageConverter> messageConverters) {
        DefaultContentTypeResolver resolver = new DefaultContentTypeResolver();
        resolver.setDefaultMimeType(MimeTypeUtils.APPLICATION_JSON);
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        // converter.setObjectMapper(new ObjectMapper()); // 如果沒用到特殊 JSON 設定，這行其實也可以簡化
        converter.setContentTypeResolver(resolver);
        messageConverters.add(converter);
        return false;
    }
}