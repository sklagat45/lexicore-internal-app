package com.lexcore.shared.local.db

import app.cash.sqldelight.Query
import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import kotlin.Any
import kotlin.Long
import kotlin.String

public class MessageQueries(
  driver: SqlDriver,
) : TransacterImpl(driver) {
  public fun <T : Any> selectByChannel(channelId: String, mapper: (
    id: String,
    case_id: String,
    channel_id: String,
    sender_id: String,
    channel: String,
    content: String?,
    mime_type: String,
    reply_to_id: String?,
    is_retracted: Long,
    created_at: Long,
  ) -> T): Query<T> = SelectByChannelQuery(channelId) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5),
      cursor.getString(6)!!,
      cursor.getString(7),
      cursor.getLong(8)!!,
      cursor.getLong(9)!!
    )
  }

  public fun selectByChannel(channelId: String): Query<Messages> = selectByChannel(channelId) { id,
      case_id, channel_id, sender_id, channel, content, mime_type, reply_to_id, is_retracted,
      created_at ->
    Messages(
      id,
      case_id,
      channel_id,
      sender_id,
      channel,
      content,
      mime_type,
      reply_to_id,
      is_retracted,
      created_at
    )
  }

  public fun <T : Any> selectByChannelPaged(
    channelId: String,
    cursor: Long?,
    limit: Long,
    mapper: (
      id: String,
      case_id: String,
      channel_id: String,
      sender_id: String,
      channel: String,
      content: String?,
      mime_type: String,
      reply_to_id: String?,
      is_retracted: Long,
      created_at: Long,
    ) -> T,
  ): Query<T> = SelectByChannelPagedQuery(channelId, cursor, limit) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5),
      cursor.getString(6)!!,
      cursor.getString(7),
      cursor.getLong(8)!!,
      cursor.getLong(9)!!
    )
  }

  public fun selectByChannelPaged(
    channelId: String,
    cursor: Long?,
    limit: Long,
  ): Query<Messages> = selectByChannelPaged(channelId, cursor, limit) { id, case_id, channel_id,
      sender_id, channel, content, mime_type, reply_to_id, is_retracted, created_at ->
    Messages(
      id,
      case_id,
      channel_id,
      sender_id,
      channel,
      content,
      mime_type,
      reply_to_id,
      is_retracted,
      created_at
    )
  }

  public fun countUnread(channelId: String): Query<Long> = CountUnreadQuery(channelId) { cursor ->
    cursor.getLong(0)!!
  }

  public fun upsert(
    id: String,
    caseId: String,
    channelId: String,
    senderId: String,
    channel: String,
    content: String?,
    mimeType: String,
    replyToId: String?,
    isRetracted: Long,
    createdAt: Long,
  ) {
    driver.execute(1_176_460_919, """
        |INSERT INTO messages VALUES (
        |    ?, ?, ?, ?, ?,
        |    ?, ?, ?, ?, ?
        |)
        |ON CONFLICT(id) DO UPDATE SET
        |    content      = excluded.content,
        |    is_retracted = excluded.is_retracted
        """.trimMargin(), 10) {
          bindString(0, id)
          bindString(1, caseId)
          bindString(2, channelId)
          bindString(3, senderId)
          bindString(4, channel)
          bindString(5, content)
          bindString(6, mimeType)
          bindString(7, replyToId)
          bindLong(8, isRetracted)
          bindLong(9, createdAt)
        }
    notifyQueries(1_176_460_919) { emit ->
      emit("messages")
    }
  }

  private inner class SelectByChannelQuery<out T : Any>(
    public val channelId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("messages", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("messages", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-309_675_320,
        """SELECT messages.id, messages.case_id, messages.channel_id, messages.sender_id, messages.channel, messages.content, messages.mime_type, messages.reply_to_id, messages.is_retracted, messages.created_at FROM messages WHERE channel_id = ? ORDER BY created_at ASC""",
        mapper, 1) {
      bindString(0, channelId)
    }

    override fun toString(): String = "Message.sq:selectByChannel"
  }

  private inner class SelectByChannelPagedQuery<out T : Any>(
    public val channelId: String,
    public val cursor: Long?,
    public val limit: Long,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("messages", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("messages", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-1_208_499_763, """
    |SELECT messages.id, messages.case_id, messages.channel_id, messages.sender_id, messages.channel, messages.content, messages.mime_type, messages.reply_to_id, messages.is_retracted, messages.created_at FROM messages
    |WHERE channel_id = ?
    |  AND (? IS NULL OR created_at < ?)
    |ORDER BY created_at DESC
    |LIMIT ?
    """.trimMargin(), mapper, 4) {
      bindString(0, channelId)
      bindLong(1, cursor)
      bindLong(2, cursor)
      bindLong(3, limit)
    }

    override fun toString(): String = "Message.sq:selectByChannelPaged"
  }

  private inner class CountUnreadQuery<out T : Any>(
    public val channelId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("messages", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("messages", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-2_045_038_250,
        """SELECT COUNT(*) FROM messages WHERE channel_id = ? AND is_retracted = 0""", mapper, 1) {
      bindString(0, channelId)
    }

    override fun toString(): String = "Message.sq:countUnread"
  }
}
