package org.tradeflow.marketdataservice.config;

import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry){
        //topics prefixed with /topic broadcasts to all subscribers
        registry.enableSimpleBroker("/topic");

        //Client messages to /app/** are routed to @MessageMapping methods
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry){

        //websocket endpoint clients connect to
        registry.addEndpoint("/ws").setAllowedOriginPatterns("*").withSockJS();
    }
}
