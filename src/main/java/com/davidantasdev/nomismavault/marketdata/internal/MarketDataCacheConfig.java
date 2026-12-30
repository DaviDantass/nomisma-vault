package com.davidantasdev.nomismavault.marketdata.internal;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Cache local de dados de mercado; pode ser substituído por Redis sem tocar no domínio. */
@Configuration
public class MarketDataCacheConfig {

  @Bean
  public CacheManager cacheManager(
      @Value("${market-data.cache.ttl}") Duration ttl,
      @Value("${market-data.indicators.cache.ttl}") Duration indicatorsTtl) {
    CaffeineCacheManager cacheManager = new CaffeineCacheManager("stock-quotes", "stock-info");
    cacheManager.setCaffeine(
        Caffeine.newBuilder().maximumSize(1_000).expireAfterWrite(ttl).recordStats());
    // Published at most once a day, so they can stay cached for longer than quotes.
    cacheManager.registerCustomCache(
        "economic-indicators",
        Caffeine.newBuilder()
            .maximumSize(100)
            .expireAfterWrite(indicatorsTtl)
            .recordStats()
            .build());
    return cacheManager;
  }
}
