package uk.gov.justice.digital.hmpps.adjustments.api.client

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.cache.annotation.Cacheable
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import reactor.core.publisher.Mono
import uk.gov.justice.digital.hmpps.adjustments.api.config.CacheConfiguration.Companion.ACTIVE_PRISONS_CACHE
import uk.gov.justice.digital.hmpps.adjustments.api.config.CacheConfiguration.Companion.AGENCIES_CACHE
import uk.gov.justice.digital.hmpps.adjustments.api.model.agencyregister.AgencyReference

@Service
class PrisonRegisterApiClient(@Qualifier("prisonRegisterApiWebClient") private val webClient: WebClient) {
  private val log = LoggerFactory.getLogger(this::class.java)

  // Exceptions propagate so that failures are never cached.
  @Cacheable(ACTIVE_PRISONS_CACHE)
  fun getActivePrisons(): List<AgencyReference> {
    log.info("Requesting active prisons from the agency register")
    return webClient.get()
      .uri("/api/agencies/type/PRISON?activeOnly=true")
      .retrieve()
      .bodyToMono(object : ParameterizedTypeReference<List<AgencyReference>>() {})
      .block()!!
  }

  // Not found (null) results are not cached.
  @Cacheable(AGENCIES_CACHE, key = "#agencyId", unless = "#result == null")
  fun getAgency(agencyId: String): AgencyReference? {
    log.info("Requesting agency $agencyId from the agency register")
    return webClient.get()
      .uri("/api/agencies/{agencyId}", agencyId)
      .retrieve()
      .bodyToMono(AgencyReference::class.java)
      .onErrorResume(WebClientResponseException.NotFound::class.java) { Mono.empty() }
      .block()
  }
}
