package uk.gov.justice.digital.hmpps.adjustments.api.client

import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import uk.gov.justice.digital.hmpps.adjustments.api.integration.SqsIntegrationTestBase
import uk.gov.justice.digital.hmpps.adjustments.api.model.agencyregister.AgencyReference
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiExtension.Companion.prisonRegisterApi
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.ACTIVE_PRISONS_URL
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.INACTIVE_AGENCY_DESCRIPTION
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.INACTIVE_AGENCY_ID
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.UNKNOWN_AGENCY_ID

class PrisonRegisterApiClientIntTest : SqsIntegrationTestBase() {

  @Autowired
  lateinit var client: PrisonRegisterApiClient

  @Autowired
  lateinit var cacheManager: CacheManager

  @BeforeEach
  fun clearCaches() {
    cacheManager.cacheNames.forEach { cacheManager.getCache(it)!!.clear() }
  }

  @AfterEach
  fun restoreStubs() {
    prisonRegisterApi.resetMappings()
    prisonRegisterApi.stubDefaults()
  }

  @Test
  fun `active prisons are requested with activeOnly=true and mapped to the minimal model`() {
    val prisons = client.getActivePrisons()

    assertThat(prisons.size).isGreaterThanOrEqualTo(2)
    assertThat(prisons).contains(AgencyReference("LDS", "Leeds"), AgencyReference("KMI", "Kirkham (HMP)"))
    prisonRegisterApi.verify(1, getRequestedFor(urlEqualTo(ACTIVE_PRISONS_URL)))
  }

  @Test
  fun `active prisons are cached between calls`() {
    client.getActivePrisons()
    client.getActivePrisons()
    client.getActivePrisons()

    prisonRegisterApi.verify(1, getRequestedFor(urlEqualTo(ACTIVE_PRISONS_URL)))
  }

  @Test
  fun `individual agency resolves and is cached`() {
    val first = client.getAgency(INACTIVE_AGENCY_ID)
    val second = client.getAgency(INACTIVE_AGENCY_ID)

    assertThat(first).isEqualTo(AgencyReference(INACTIVE_AGENCY_ID, INACTIVE_AGENCY_DESCRIPTION))
    assertThat(second).isEqualTo(first)
    prisonRegisterApi.verify(1, getRequestedFor(urlEqualTo("/api/agencies/$INACTIVE_AGENCY_ID")))
  }

  @Test
  fun `unknown agency returns null and is not cached`() {
    assertThat(client.getAgency(UNKNOWN_AGENCY_ID)).isNull()
    assertThat(client.getAgency(UNKNOWN_AGENCY_ID)).isNull()

    prisonRegisterApi.verify(2, getRequestedFor(urlEqualTo("/api/agencies/$UNKNOWN_AGENCY_ID")))
  }

  @Test
  fun `active prisons errors are not cached`() {
    prisonRegisterApi.resetMappings()
    prisonRegisterApi.stubActivePrisonsError()

    assertThatThrownBy { client.getActivePrisons() }.isNotNull()

    prisonRegisterApi.resetMappings()
    prisonRegisterApi.stubActivePrisons()

    assertThat(client.getActivePrisons()).isNotEmpty()
    prisonRegisterApi.verify(2, getRequestedFor(urlEqualTo(ACTIVE_PRISONS_URL)))
  }

  @Test
  fun `individual agency errors are not cached`() {
    prisonRegisterApi.stubAgencyError("ERR1")
    assertThatThrownBy { client.getAgency("ERR1") }.isNotNull()

    prisonRegisterApi.resetMappings()
    prisonRegisterApi.stubAgency("ERR1", "Recovered")

    assertThat(client.getAgency("ERR1")).isEqualTo(AgencyReference("ERR1", "Recovered"))
  }
}
