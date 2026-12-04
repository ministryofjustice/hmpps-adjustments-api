package uk.gov.justice.digital.hmpps.adjustments.api.model.agencyregister

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class AgencyReference(
  val agencyId: String,
  val description: String? = null,
)
