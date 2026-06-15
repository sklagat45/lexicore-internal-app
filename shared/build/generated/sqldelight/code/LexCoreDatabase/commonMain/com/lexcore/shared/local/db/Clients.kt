package com.lexcore.shared.local.db

import kotlin.Long
import kotlin.String

public data class Clients(
  public val id: String,
  public val firm_id: String,
  public val first_name: String,
  public val last_name: String,
  public val full_name: String,
  public val email: String,
  public val phone: String?,
  public val address: String?,
  public val id_verified: Long,
  public val portal_access_enabled: Long,
  public val preferred_language: String,
  public val gdpr_consent_at: Long?,
  public val created_at: Long,
  public val updated_at: Long,
  public val synced_at: Long?,
)
