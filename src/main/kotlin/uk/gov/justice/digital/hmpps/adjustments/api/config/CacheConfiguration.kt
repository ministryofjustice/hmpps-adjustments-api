package uk.gov.justice.digital.hmpps.adjustments.api.config

import com.github.benmanes.caffeine.cache.Caffeine
import com.github.benmanes.caffeine.cache.Ticker
import org.springframework.beans.factory.annotation.Value
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.cache.caffeine.CaffeineCacheManager
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Duration

@Configuration
@EnableCaching
class CacheConfiguration(
  @Value("\${prison-register.cache.ttl-hours:24}") private val prisonRegisterCacheTtlHours: Long,
) {

  @Bean
  fun cacheManager(): CacheManager = buildCacheManager(Ticker.systemTicker())

  fun buildCacheManager(ticker: Ticker): CacheManager = CaffeineCacheManager(ACTIVE_PRISONS_CACHE, AGENCIES_CACHE).apply {
    setCaffeine(Caffeine.newBuilder().ticker(ticker).expireAfterWrite(Duration.ofHours(prisonRegisterCacheTtlHours)))
  }

  companion object {
    const val ACTIVE_PRISONS_CACHE = "activePrisons"
    const val AGENCIES_CACHE = "agencies"
  }
}
