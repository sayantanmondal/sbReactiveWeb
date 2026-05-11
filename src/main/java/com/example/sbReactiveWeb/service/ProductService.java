package com.example.sbReactiveWeb.service;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.reactor.bulkhead.operator.BulkheadOperator;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.github.resilience4j.reactor.ratelimiter.operator.RateLimiterOperator;
import lombok.RequiredArgsConstructor;
import org.reactivestreams.Publisher;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final WebClient webClient;
    private final RateLimiter rateLimiter;
    private CircuitBreaker circuitBreaker;
    private Bulkhead bulkhead;

    public Flux<String> getProducts(){
        return Flux.range(1,100) // Flux range = simulate upstream burst traffic
                .limitRate(10) // Backpressure concern consumer says: give me only 10 at a time.This slows request consumption.
                .onBackpressureBuffer(50, dropped->System.out.println("Dropped: "+ dropped)) /*If producer faster than consumer: keep only 50 buffered. beyond that -> drop oldest.*/
                .flatMap(a-> callDownStream(a)) //Simulate async pipeline
                .onErrorContinue((ex,obj) -> System.out.println("Handled: "+ ex.getMessage())); //Fallback
    }

    private Mono<String> callDownStream(Integer id) {
        return webClient.get()
                .uri("/product/"+id)
                .retrieve()
                .bodyToMono(String.class)
                .transformDeferred(
                        RateLimiterOperator.of(rateLimiter) //1) THROTTLING---------------- controls rate/sec
                ).transformDeferred(
                        BulkheadOperator.of(bulkhead)
                ).transformDeferred(CircuitBreakerOperator.of(circuitBreaker) //2) CONCURRENCY CONTROL ---------------------- max parallel execution
                ).retryWhen(
                        Retry.backoff(3, Duration.ofMillis(300)) //TRANSIENT FAILURE HANDLING - retry temporary issues
                                .filter(ex -> ex instanceof  RuntimeException)
                ).onErrorResume(ex-> Mono.just("fallback-product"+id)); //graceful degradation
    }
}
