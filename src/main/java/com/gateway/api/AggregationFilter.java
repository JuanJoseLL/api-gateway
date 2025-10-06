package com.gateway.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

@Component
public class AggregationFilter implements GatewayFilter { 
 
    @Autowired 
    private WebClient.Builder webClientBuilder; 
 
    @Override 
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (exchange.getRequest().getPath().value().equals("/aggregated-info")) { 
            return aggregateResponses(exchange); 
        } 
        return chain.filter(exchange); 
    } 
 
    private Mono<Void> aggregateResponses(ServerWebExchange exchange) {
        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");

        WebClient webClient = webClientBuilder.build();

        Mono<String> clasesInfo = webClientBuilder.build().get()
            .uri("http://clases-service/clases")
                .headers(headers -> headers.set("Authorization", authHeader))
                .retrieve()
            .bodyToMono(String.class);
 
        Mono<String> entrenadoresInfo = webClientBuilder.build().get()
            .uri("http://entrenadores-service/entrenadores")
                .headers(headers -> headers.set("Authorization", authHeader))
                .retrieve()
            .bodyToMono(String.class); 
 
        return Mono.zip(clasesInfo, entrenadoresInfo, (clases, entrenadores) -> {
                Map<String, String> result = new HashMap<>(); 
                result.put("clases", clases);
                result.put("entrenadores", entrenadores);
                return result; 
            }) 
            .flatMap(result -> {
                try {
                    exchange.getResponse().setStatusCode(HttpStatus.OK);
                    exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                    return exchange.getResponse().writeWith(Mono.just(exchange.getResponse()
                        .bufferFactory().wrap(new ObjectMapper().writeValueAsBytes(result))));
                } catch (Exception e) {
                    exchange.getResponse().setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR);
                    return exchange.getResponse().setComplete();
                }
            }); 
    } 
} 