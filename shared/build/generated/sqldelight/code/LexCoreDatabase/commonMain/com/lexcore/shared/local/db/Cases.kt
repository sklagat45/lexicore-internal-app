package com.lexcore.shared.local.db

import kotlin.Long
import kotlin.String

public data class Cases(
  public val id: String,
  public val firm_id: String,
  public val client_id: String,
  public val case_number: String,
  public val title: String,
  public val description: String?,
  public val practice_area: String,
  public val stage: String,
  public val priority: String,
  public val legal_hold: Long,
  public val jurisdiction: String?,
  public val opposing_party: String?,
  public val court_case_number: String?,
  public val estimated_value: Long?,
  public val closed_at: Long?,
  public val created_at: Long,
  public val updated_at: Long,
  public val synced_at: Long?,
)
