package com.lexcore.shared.local.db.shared

import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.AfterVersion
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import com.lexcore.shared.local.db.CaseQueries
import com.lexcore.shared.local.db.ClientQueries
import com.lexcore.shared.local.db.LexCoreDatabase
import com.lexcore.shared.local.db.MessageQueries
import kotlin.Long
import kotlin.Unit
import kotlin.reflect.KClass

internal val KClass<LexCoreDatabase>.schema: SqlSchema<QueryResult.Value<Unit>>
  get() = LexCoreDatabaseImpl.Schema

internal fun KClass<LexCoreDatabase>.newInstance(driver: SqlDriver): LexCoreDatabase =
    LexCoreDatabaseImpl(driver)

private class LexCoreDatabaseImpl(
  driver: SqlDriver,
) : TransacterImpl(driver), LexCoreDatabase {
  override val caseQueries: CaseQueries = CaseQueries(driver)

  override val clientQueries: ClientQueries = ClientQueries(driver)

  override val messageQueries: MessageQueries = MessageQueries(driver)

  public object Schema : SqlSchema<QueryResult.Value<Unit>> {
    override val version: Long
      get() = 1

    override fun create(driver: SqlDriver): QueryResult.Value<Unit> {
      driver.execute(null, """
          |CREATE TABLE IF NOT EXISTS cases (
          |    id               TEXT NOT NULL PRIMARY KEY,
          |    firm_id          TEXT NOT NULL,
          |    client_id        TEXT NOT NULL,
          |    case_number      TEXT NOT NULL,
          |    title            TEXT NOT NULL,
          |    description      TEXT,
          |    practice_area    TEXT NOT NULL,
          |    stage            TEXT NOT NULL,
          |    priority         TEXT NOT NULL,
          |    legal_hold       INTEGER NOT NULL DEFAULT 0,
          |    jurisdiction     TEXT,
          |    opposing_party   TEXT,
          |    court_case_number TEXT,
          |    estimated_value  INTEGER,
          |    closed_at        INTEGER,
          |    created_at       INTEGER NOT NULL,
          |    updated_at       INTEGER NOT NULL,
          |    synced_at        INTEGER
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE IF NOT EXISTS clients (
          |    id                    TEXT NOT NULL PRIMARY KEY,
          |    firm_id               TEXT NOT NULL,
          |    first_name            TEXT NOT NULL,
          |    last_name             TEXT NOT NULL,
          |    full_name             TEXT NOT NULL,
          |    email                 TEXT NOT NULL,
          |    phone                 TEXT,
          |    address               TEXT,
          |    id_verified           INTEGER NOT NULL DEFAULT 0,
          |    portal_access_enabled INTEGER NOT NULL DEFAULT 0,
          |    preferred_language    TEXT NOT NULL DEFAULT 'en',
          |    gdpr_consent_at       INTEGER,
          |    created_at            INTEGER NOT NULL,
          |    updated_at            INTEGER NOT NULL,
          |    synced_at             INTEGER
          |)
          """.trimMargin(), 0)
      driver.execute(null, """
          |CREATE TABLE IF NOT EXISTS messages (
          |    id           TEXT NOT NULL PRIMARY KEY,
          |    case_id      TEXT NOT NULL,
          |    channel_id   TEXT NOT NULL,
          |    sender_id    TEXT NOT NULL,
          |    channel      TEXT NOT NULL,
          |    content      TEXT,
          |    mime_type    TEXT NOT NULL DEFAULT 'text/plain',
          |    reply_to_id  TEXT,
          |    is_retracted INTEGER NOT NULL DEFAULT 0,
          |    created_at   INTEGER NOT NULL
          |)
          """.trimMargin(), 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS cases_firm_idx   ON cases(firm_id)", 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS cases_stage_idx  ON cases(stage)", 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS cases_client_idx ON cases(client_id)", 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS clients_firm_idx  ON clients(firm_id)", 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS clients_email_idx ON clients(email)", 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS msg_channel_idx ON messages(channel_id)", 0)
      driver.execute(null, "CREATE INDEX IF NOT EXISTS msg_case_idx    ON messages(case_id)", 0)
      return QueryResult.Unit
    }

    override fun migrate(
      driver: SqlDriver,
      oldVersion: Long,
      newVersion: Long,
      vararg callbacks: AfterVersion,
    ): QueryResult.Value<Unit> = QueryResult.Unit
  }
}
