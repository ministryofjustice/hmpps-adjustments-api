package uk.gov.justice.digital.hmpps.adjustments.api.config

import com.github.benmanes.caffeine.cache.Ticker
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.adjustments.api.config.CacheConfiguration.Companion.AGENCIES_CACHE
import java.time.Duration
import java.util.concurrent.atomic.AtomicLong

class CacheConfigurationTest {

  private val nanos = AtomicLong()
  private val ticker = Ticker { nanos.get() }

  private fun advance(duration: Duration) = nanos.addAndGet(duration.toNanos())

  @Test
  fun `entries are served until the configured ttl then expire and can be set again`() {
    val cache = CacheConfiguration(prisonRegisterCacheTtlHours = 2).buildCacheManager(ticker).getCache(AGENCIES_CACHE)!!

    cache.put("LDS", "Leeds (HMP)")
    assertThat(cache.get("LDS")?.get()).isEqualTo("Leeds (HMP)")

    advance(Duration.ofHours(1))
    assertThat(cache.get("LDS")?.get()).isEqualTo("Leeds (HMP)")

    advance(Duration.ofHours(1).plusMinutes(1))
    assertThat(cache.get("LDS")).isNull()

    cache.put("LDS", "Leeds (HMP) updated")
    assertThat(cache.get("LDS")?.get()).isEqualTo("Leeds (HMP) updated")
  }

  @Test
  fun `ttl is taken from the configured value`() {
    val cache = CacheConfiguration(prisonRegisterCacheTtlHours = 1).buildCacheManager(ticker).getCache(AGENCIES_CACHE)!!

    cache.put("LDS", "Leeds (HMP)")
    advance(Duration.ofMinutes(61))

    assertThat(cache.get("LDS")).isNull()
  }
}
