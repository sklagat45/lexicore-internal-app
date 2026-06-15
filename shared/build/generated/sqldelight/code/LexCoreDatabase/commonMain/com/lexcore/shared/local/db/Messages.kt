package com.lexcore.shared.local.db

import kotlin.Long
import kotlin.String

public data class Messages(
  public val id: String,
  public val case_id: String,
  public val channel_id: String,
  public val sender_id: String,
  public val channel: String,
  public val content: String?,
  public val mime_type: String,
  public val reply_to_id: String?,
  public val is_retracted: Long,
  public val created_at: Long,
)
