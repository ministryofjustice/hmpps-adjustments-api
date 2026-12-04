package uk.gov.justice.digital.hmpps.adjustments.api.service

import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import uk.gov.justice.digital.hmpps.adjustments.api.integration.SqsIntegrationTestBase
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiExtension.Companion.prisonRegisterApi
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.ACTIVE_PRISONS_URL
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.INACTIVE_AGENCY_DESCRIPTION
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.INACTIVE_AGENCY_ID
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.NON_PRISON_AGENCY_DESCRIPTION
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.NON_PRISON_AGENCY_ID
import uk.gov.justice.digital.hmpps.adjustments.api.wiremock.PrisonRegisterApiMockServer.Companion.UNKNOWN_AGENCY_ID

class PrisonReferenceServiceIntTest : SqsIntegrationTestBase() {

  @Autowired
  lateinit var service: PrisonReferenceService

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
  fun `several lookups of active prisons only call the active prisons endpoint once`() {
    assertThat(service.getPrisonName("LDS")).isEqualTo("Leeds")
    assertThat(service.getPrisonName("KMI")).isEqualTo("Kirkham (HMP)")
    assertThat(service.getPrisonName("LDS")).isEqualTo("Leeds")

    prisonRegisterApi.verify(1, getRequestedFor(urlEqualTo(ACTIVE_PRISONS_URL)))
    prisonRegisterApi.verify(0, getRequestedFor(urlEqualTo("/api/agencies/LDS")))
  }

  @Test
  fun `inactive agency falls back to the individual lookup which is then cached`() {
    assertThat(service.getPrisonName(INACTIVE_AGENCY_ID)).isEqualTo(INACTIVE_AGENCY_DESCRIPTION)
    assertThat(service.getPrisonName(INACTIVE_AGENCY_ID)).isEqualTo(INACTIVE_AGENCY_DESCRIPTION)

    prisonRegisterApi.verify(1, getRequestedFor(urlEqualTo(ACTIVE_PRISONS_URL)))
    prisonRegisterApi.verify(1, getRequestedFor(urlEqualTo("/api/agencies/$INACTIVE_AGENCY_ID")))
  }

  @Test
  fun `non prison agency such as OUT resolves via the individual lookup`() {
    assertThat(service.getPrisonName(NON_PRISON_AGENCY_ID)).isEqualTo(NON_PRISON_AGENCY_DESCRIPTION)
  }

  @Test
  fun `unknown agency resolves to null`() {
    assertThat(service.getPrisonName(UNKNOWN_AGENCY_ID)).isNull()
  }

  @Test
  fun `register failure resolves to null and is not cached`() {
    prisonRegisterApi.resetMappings()
    prisonRegisterApi.stubActivePrisonsError()
    prisonRegisterApi.stubAgencyError(INACTIVE_AGENCY_ID)

    assertThat(service.getPrisonName("LDS")).isNull()
    assertThat(service.getPrisonName(INACTIVE_AGENCY_ID)).isNull()

    prisonRegisterApi.resetMappings()
    prisonRegisterApi.stubDefaults()

    assertThat(service.getPrisonName("LDS")).isEqualTo("Leeds")
    assertThat(service.getPrisonName(INACTIVE_AGENCY_ID)).isEqualTo(INACTIVE_AGENCY_DESCRIPTION)
  }
}
