package com.lexcore.shared.local.db

import app.cash.sqldelight.Query
import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import kotlin.Any
import kotlin.Long
import kotlin.String

public class CaseQueries(
  driver: SqlDriver,
) : TransacterImpl(driver) {
  public fun <T : Any> selectAllByFirm(firmId: String, mapper: (
    id: String,
    firm_id: String,
    client_id: String,
    case_number: String,
    title: String,
    description: String?,
    practice_area: String,
    stage: String,
    priority: String,
    legal_hold: Long,
    jurisdiction: String?,
    opposing_party: String?,
    court_case_number: String?,
    estimated_value: Long?,
    closed_at: Long?,
    created_at: Long,
    updated_at: Long,
    synced_at: Long?,
  ) -> T): Query<T> = SelectAllByFirmQuery(firmId) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5),
      cursor.getString(6)!!,
      cursor.getString(7)!!,
      cursor.getString(8)!!,
      cursor.getLong(9)!!,
      cursor.getString(10),
      cursor.getString(11),
      cursor.getString(12),
      cursor.getLong(13),
      cursor.getLong(14),
      cursor.getLong(15)!!,
      cursor.getLong(16)!!,
      cursor.getLong(17)
    )
  }

  public fun selectAllByFirm(firmId: String): Query<Cases> = selectAllByFirm(firmId) { id, firm_id,
      client_id, case_number, title, description, practice_area, stage, priority, legal_hold,
      jurisdiction, opposing_party, court_case_number, estimated_value, closed_at, created_at,
      updated_at, synced_at ->
    Cases(
      id,
      firm_id,
      client_id,
      case_number,
      title,
      description,
      practice_area,
      stage,
      priority,
      legal_hold,
      jurisdiction,
      opposing_party,
      court_case_number,
      estimated_value,
      closed_at,
      created_at,
      updated_at,
      synced_at
    )
  }

  public fun <T : Any> selectById(
    id: String,
    firmId: String,
    mapper: (
      id: String,
      firm_id: String,
      client_id: String,
      case_number: String,
      title: String,
      description: String?,
      practice_area: String,
      stage: String,
      priority: String,
      legal_hold: Long,
      jurisdiction: String?,
      opposing_party: String?,
      court_case_number: String?,
      estimated_value: Long?,
      closed_at: Long?,
      created_at: Long,
      updated_at: Long,
      synced_at: Long?,
    ) -> T,
  ): Query<T> = SelectByIdQuery(id, firmId) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5),
      cursor.getString(6)!!,
      cursor.getString(7)!!,
      cursor.getString(8)!!,
      cursor.getLong(9)!!,
      cursor.getString(10),
      cursor.getString(11),
      cursor.getString(12),
      cursor.getLong(13),
      cursor.getLong(14),
      cursor.getLong(15)!!,
      cursor.getLong(16)!!,
      cursor.getLong(17)
    )
  }

  public fun selectById(id: String, firmId: String): Query<Cases> = selectById(id, firmId) { id_,
      firm_id, client_id, case_number, title, description, practice_area, stage, priority,
      legal_hold, jurisdiction, opposing_party, court_case_number, estimated_value, closed_at,
      created_at, updated_at, synced_at ->
    Cases(
      id_,
      firm_id,
      client_id,
      case_number,
      title,
      description,
      practice_area,
      stage,
      priority,
      legal_hold,
      jurisdiction,
      opposing_party,
      court_case_number,
      estimated_value,
      closed_at,
      created_at,
      updated_at,
      synced_at
    )
  }

  public fun <T : Any> selectActive(firmId: String, mapper: (
    id: String,
    firm_id: String,
    client_id: String,
    case_number: String,
    title: String,
    description: String?,
    practice_area: String,
    stage: String,
    priority: String,
    legal_hold: Long,
    jurisdiction: String?,
    opposing_party: String?,
    court_case_number: String?,
    estimated_value: Long?,
    closed_at: Long?,
    created_at: Long,
    updated_at: Long,
    synced_at: Long?,
  ) -> T): Query<T> = SelectActiveQuery(firmId) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5),
      cursor.getString(6)!!,
      cursor.getString(7)!!,
      cursor.getString(8)!!,
      cursor.getLong(9)!!,
      cursor.getString(10),
      cursor.getString(11),
      cursor.getString(12),
      cursor.getLong(13),
      cursor.getLong(14),
      cursor.getLong(15)!!,
      cursor.getLong(16)!!,
      cursor.getLong(17)
    )
  }

  public fun selectActive(firmId: String): Query<Cases> = selectActive(firmId) { id, firm_id,
      client_id, case_number, title, description, practice_area, stage, priority, legal_hold,
      jurisdiction, opposing_party, court_case_number, estimated_value, closed_at, created_at,
      updated_at, synced_at ->
    Cases(
      id,
      firm_id,
      client_id,
      case_number,
      title,
      description,
      practice_area,
      stage,
      priority,
      legal_hold,
      jurisdiction,
      opposing_party,
      court_case_number,
      estimated_value,
      closed_at,
      created_at,
      updated_at,
      synced_at
    )
  }

  public fun countByFirm(firmId: String): Query<Long> = CountByFirmQuery(firmId) { cursor ->
    cursor.getLong(0)!!
  }

  public fun upsert(
    id: String,
    firmId: String,
    clientId: String,
    caseNumber: String,
    title: String,
    description: String?,
    practiceArea: String,
    stage: String,
    priority: String,
    legalHold: Long,
    jurisdiction: String?,
    opposingParty: String?,
    courtCaseNumber: String?,
    estimatedValue: Long?,
    closedAt: Long?,
    createdAt: Long,
    updatedAt: Long,
    syncedAt: Long?,
  ) {
    driver.execute(244_504_474, """
        |INSERT INTO cases VALUES (
        |    ?, ?, ?, ?, ?, ?,
        |    ?, ?, ?, ?, ?,
        |    ?, ?, ?, ?,
        |    ?, ?, ?
        |)
        |ON CONFLICT(id) DO UPDATE SET
        |    title = excluded.title,
        |    description = excluded.description,
        |    stage = excluded.stage,
        |    priority = excluded.priority,
        |    legal_hold = excluded.legal_hold,
        |    updated_at = excluded.updated_at,
        |    synced_at = excluded.synced_at
        """.trimMargin(), 18) {
          bindString(0, id)
          bindString(1, firmId)
          bindString(2, clientId)
          bindString(3, caseNumber)
          bindString(4, title)
          bindString(5, description)
          bindString(6, practiceArea)
          bindString(7, stage)
          bindString(8, priority)
          bindLong(9, legalHold)
          bindString(10, jurisdiction)
          bindString(11, opposingParty)
          bindString(12, courtCaseNumber)
          bindLong(13, estimatedValue)
          bindLong(14, closedAt)
          bindLong(15, createdAt)
          bindLong(16, updatedAt)
          bindLong(17, syncedAt)
        }
    notifyQueries(244_504_474) { emit ->
      emit("cases")
    }
  }

  public fun delete(id: String, firmId: String) {
    driver.execute(-252_558_314, """DELETE FROM cases WHERE id = ? AND firm_id = ?""", 2) {
          bindString(0, id)
          bindString(1, firmId)
        }
    notifyQueries(-252_558_314) { emit ->
      emit("cases")
    }
  }

  private inner class SelectAllByFirmQuery<out T : Any>(
    public val firmId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("cases", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("cases", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(1_905_093_775,
        """SELECT cases.id, cases.firm_id, cases.client_id, cases.case_number, cases.title, cases.description, cases.practice_area, cases.stage, cases.priority, cases.legal_hold, cases.jurisdiction, cases.opposing_party, cases.court_case_number, cases.estimated_value, cases.closed_at, cases.created_at, cases.updated_at, cases.synced_at FROM cases WHERE firm_id = ? ORDER BY updated_at DESC""",
        mapper, 1) {
      bindString(0, firmId)
    }

    override fun toString(): String = "Case.sq:selectAllByFirm"
  }

  private inner class SelectByIdQuery<out T : Any>(
    public val id: String,
    public val firmId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("cases", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("cases", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(463_779_801,
        """SELECT cases.id, cases.firm_id, cases.client_id, cases.case_number, cases.title, cases.description, cases.practice_area, cases.stage, cases.priority, cases.legal_hold, cases.jurisdiction, cases.opposing_party, cases.court_case_number, cases.estimated_value, cases.closed_at, cases.created_at, cases.updated_at, cases.synced_at FROM cases WHERE id = ? AND firm_id = ? LIMIT 1""",
        mapper, 2) {
      bindString(0, id)
      bindString(1, firmId)
    }

    override fun toString(): String = "Case.sq:selectById"
  }

  private inner class SelectActiveQuery<out T : Any>(
    public val firmId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("cases", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("cases", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-1_031_867_059,
        """SELECT cases.id, cases.firm_id, cases.client_id, cases.case_number, cases.title, cases.description, cases.practice_area, cases.stage, cases.priority, cases.legal_hold, cases.jurisdiction, cases.opposing_party, cases.court_case_number, cases.estimated_value, cases.closed_at, cases.created_at, cases.updated_at, cases.synced_at FROM cases WHERE firm_id = ? AND stage != 'CLOSED' ORDER BY updated_at DESC""",
        mapper, 1) {
      bindString(0, firmId)
    }

    override fun toString(): String = "Case.sq:selectActive"
  }

  private inner class CountByFirmQuery<out T : Any>(
    public val firmId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("cases", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("cases", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-1_547_700_839,
        """SELECT COUNT(*) FROM cases WHERE firm_id = ? AND stage != 'CLOSED'""", mapper, 1) {
      bindString(0, firmId)
    }

    override fun toString(): String = "Case.sq:countByFirm"
  }
}
