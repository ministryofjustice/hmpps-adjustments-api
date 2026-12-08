package uk.gov.justice.digital.hmpps.adjustments.api.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.adjustments.api.client.PrisonRegisterApiClient

@Service
class PrisonReferenceService(private val prisonRegisterApiClient: PrisonRegisterApiClient) {
  private val log = LoggerFactory.getLogger(this::class.java)

  /**
   * Resolves an agency id to its display name using the cached active prison list, falling back to an
   * individual lookup for inactive/historical/non-PRISON agencies. Returns null if it cannot be resolved,
   * as the name is display-only enrichment.
   */
  fun getPrisonName(agencyId: String): String? = try {
    val activePrison = prisonRegisterApiClient.getActivePrisons().firstOrNull { it.agencyId == agencyId }
    if (activePrison != null) {
      activePrison.description
    } else {
      prisonRegisterApiClient.getAgency(agencyId)?.description
        ?: null.also { log.warn("Agency $agencyId could not be resolved from the agency register") }
    }
  } catch (e: Exception) {
    log.error("Failed to look up agency $agencyId from the agency register", e)
    null
  }
}
