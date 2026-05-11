package com.example.sbReactiveWeb.config;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class ResilienceConfig {
    /*
        RateLimiter = throttling concern

        Business meaning:
        Allow only 5 downstream calls/sec.
        If 100 requests come instantly -> most are rejected immediately.
    */
    @Bean
    public RateLimiter rateLimiter(){
        RateLimiterConfig config =
                RateLimiterConfig.custom()
                        .limitForPeriod(5)
                        .limitRefreshPeriod(Duration.ofSeconds(1))
                        .timeoutDuration(Duration.ZERO)
                        .build();
        return RateLimiter.of("productLimiter",config);
    }
    /*
            CircuitBreaker = resilience concern

            If downstream keeps failing:
                stop calling it temporarily.

            Instead of:
                hammering dead service

            We:
                fail fast.
        */
    @Bean
    public CircuitBreaker circuitBreaker(){
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(50)
                .minimumNumberOfCalls(5)
                .slidingWindowSize(10)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .build();
        return CircuitBreaker.of("productCB", config);
    }

    /*
        Bulkhead = concurrency concern

        Only 3 concurrent downstream executions allowed.

        Prevents:
            thread exhaustion
            connection pool exhaustion
            CPU exhaustion
    */
    @Bean
    public Bulkhead bulkhead(){
        BulkheadConfig config = BulkheadConfig.custom()
                .maxConcurrentCalls(3)
                .maxWaitDuration(Duration.ZERO)
                .build();

        return Bulkhead.of("productBH", config);
    }


}
