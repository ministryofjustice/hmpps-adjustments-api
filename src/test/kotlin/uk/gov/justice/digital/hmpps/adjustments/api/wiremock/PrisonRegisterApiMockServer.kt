package uk.gov.justice.digital.hmpps.adjustments.api.wiremock

import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.junit.jupiter.api.extension.AfterAllCallback
import org.junit.jupiter.api.extension.BeforeAllCallback
import org.junit.jupiter.api.extension.BeforeEachCallback
import org.junit.jupiter.api.extension.ExtensionContext

/*
    This class mocks the HMPPS Agency Register.
 */
class PrisonRegisterApiExtension :
  BeforeAllCallback,
  AfterAllCallback,
  BeforeEachCallback {
  companion object {
    @JvmField
    val prisonRegisterApi = PrisonRegisterApiMockServer()
  }

  override fun beforeAll(context: ExtensionContext) {
    prisonRegisterApi.start()
    prisonRegisterApi.stubDefaults()
  }

  override fun beforeEach(context: ExtensionContext) {
    prisonRegisterApi.resetRequests()
  }

  override fun afterAll(context: ExtensionContext) {
    prisonRegisterApi.stop()
  }
}

class PrisonRegisterApiMockServer : WireMockServer(WIREMOCK_PORT) {
  companion object {
    private const val WIREMOCK_PORT = 8337
    const val ACTIVE_PRISONS_URL = "/api/agencies/type/PRISON?activeOnly=true"
    const val INACTIVE_AGENCY_ID = "ZZGHI"
    const val INACTIVE_AGENCY_DESCRIPTION = "Closed (HMP)"
    const val UNKNOWN_AGENCY_ID = "NOPE"
    const val NON_PRISON_AGENCY_ID = "OUT"
    const val NON_PRISON_AGENCY_DESCRIPTION = "Outside"

    val ACTIVE_PRISONS = mapOf(
      "LDS" to "Leeds",
      "DNI" to "DNI Prison",
      "MRG" to "Moorgate",
      "KMI" to "Kirkham (HMP)",
      "PNI" to "Preston (HMP)",
      "BMI" to "Birmingham (HMP)",
      "ACI" to "Arrington (HMP)",
    )
  }

  fun stubDefaults() {
    stubActivePrisons()
    stubAgency(INACTIVE_AGENCY_ID, INACTIVE_AGENCY_DESCRIPTION, active = false, agencyType = "INST")
    stubAgency(NON_PRISON_AGENCY_ID, NON_PRISON_AGENCY_DESCRIPTION, agencyType = "OTHER")
    stubAgencyNotFound(UNKNOWN_AGENCY_ID)
  }

  fun stubActivePrisons(prisons: Map<String, String> = ACTIVE_PRISONS) {
    stubFor(
      get(urlEqualTo(ACTIVE_PRISONS_URL))
        .willReturn(
          aResponse()
            .withHeader("Content-Type", "application/json")
            .withBody(prisons.entries.joinToString(prefix = "[", postfix = "]") { agencyJson(it.key, it.value, true, "PRISON") })
            .withStatus(200),
        ),
    )
  }

  fun stubActivePrisonsError(status: Int = 500) {
    stubFor(get(urlEqualTo(ACTIVE_PRISONS_URL)).willReturn(aResponse().withStatus(status)))
  }

  fun stubAgency(agencyId: String, description: String, active: Boolean = true, agencyType: String = "PRISON") {
    stubFor(
      get(urlEqualTo("/api/agencies/$agencyId"))
        .willReturn(
          aResponse()
            .withHeader("Content-Type", "application/json")
            .withBody(agencyJson(agencyId, description, active, agencyType))
            .withStatus(200),
        ),
    )
  }

  fun stubAgencyNotFound(agencyId: String) {
    stubFor(get(urlEqualTo("/api/agencies/$agencyId")).willReturn(aResponse().withStatus(404)))
  }

  fun stubAgencyError(agencyId: String, status: Int = 500) {
    stubFor(get(urlEqualTo("/api/agencies/$agencyId")).willReturn(aResponse().withStatus(status)))
  }

  // Realistic payload including fields Adjustments does not use.
  private fun agencyJson(agencyId: String, description: String, active: Boolean, agencyType: String) = """
    {
      "agencyId": "$agencyId",
      "description": "$description",
      "longDescription": "$description long",
      "agencyType": "$agencyType",
      "active": $active,
      "prisonType": "HMP",
      "area": "North",
      "region": "Yorkshire",
      "addresses": [{"addressId": 1, "addressLine1": "1 Secret Street", "postcode": "AB1 2CD"}],
      "phoneNumbers": [{"number": "01234 567890", "type": "BUS"}],
      "emails": [{"email": "reception@example.com"}]
    }
  """.trimIndent()
}
