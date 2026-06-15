package com.lexcore.shared.local.db

import app.cash.sqldelight.Query
import app.cash.sqldelight.TransacterImpl
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import kotlin.Any
import kotlin.Long
import kotlin.String

public class ClientQueries(
  driver: SqlDriver,
) : TransacterImpl(driver) {
  public fun <T : Any> selectAllByFirm(firmId: String, mapper: (
    id: String,
    firm_id: String,
    first_name: String,
    last_name: String,
    full_name: String,
    email: String,
    phone: String?,
    address: String?,
    id_verified: Long,
    portal_access_enabled: Long,
    preferred_language: String,
    gdpr_consent_at: Long?,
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
      cursor.getString(5)!!,
      cursor.getString(6),
      cursor.getString(7),
      cursor.getLong(8)!!,
      cursor.getLong(9)!!,
      cursor.getString(10)!!,
      cursor.getLong(11),
      cursor.getLong(12)!!,
      cursor.getLong(13)!!,
      cursor.getLong(14)
    )
  }

  public fun selectAllByFirm(firmId: String): Query<Clients> = selectAllByFirm(firmId) { id,
      firm_id, first_name, last_name, full_name, email, phone, address, id_verified,
      portal_access_enabled, preferred_language, gdpr_consent_at, created_at, updated_at,
      synced_at ->
    Clients(
      id,
      firm_id,
      first_name,
      last_name,
      full_name,
      email,
      phone,
      address,
      id_verified,
      portal_access_enabled,
      preferred_language,
      gdpr_consent_at,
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
      first_name: String,
      last_name: String,
      full_name: String,
      email: String,
      phone: String?,
      address: String?,
      id_verified: Long,
      portal_access_enabled: Long,
      preferred_language: String,
      gdpr_consent_at: Long?,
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
      cursor.getString(5)!!,
      cursor.getString(6),
      cursor.getString(7),
      cursor.getLong(8)!!,
      cursor.getLong(9)!!,
      cursor.getString(10)!!,
      cursor.getLong(11),
      cursor.getLong(12)!!,
      cursor.getLong(13)!!,
      cursor.getLong(14)
    )
  }

  public fun selectById(id: String, firmId: String): Query<Clients> = selectById(id, firmId) { id_,
      firm_id, first_name, last_name, full_name, email, phone, address, id_verified,
      portal_access_enabled, preferred_language, gdpr_consent_at, created_at, updated_at,
      synced_at ->
    Clients(
      id_,
      firm_id,
      first_name,
      last_name,
      full_name,
      email,
      phone,
      address,
      id_verified,
      portal_access_enabled,
      preferred_language,
      gdpr_consent_at,
      created_at,
      updated_at,
      synced_at
    )
  }

  public fun <T : Any> searchByName(
    firmId: String,
    query: String,
    mapper: (
      id: String,
      firm_id: String,
      first_name: String,
      last_name: String,
      full_name: String,
      email: String,
      phone: String?,
      address: String?,
      id_verified: Long,
      portal_access_enabled: Long,
      preferred_language: String,
      gdpr_consent_at: Long?,
      created_at: Long,
      updated_at: Long,
      synced_at: Long?,
    ) -> T,
  ): Query<T> = SearchByNameQuery(firmId, query) { cursor ->
    mapper(
      cursor.getString(0)!!,
      cursor.getString(1)!!,
      cursor.getString(2)!!,
      cursor.getString(3)!!,
      cursor.getString(4)!!,
      cursor.getString(5)!!,
      cursor.getString(6),
      cursor.getString(7),
      cursor.getLong(8)!!,
      cursor.getLong(9)!!,
      cursor.getString(10)!!,
      cursor.getLong(11),
      cursor.getLong(12)!!,
      cursor.getLong(13)!!,
      cursor.getLong(14)
    )
  }

  public fun searchByName(firmId: String, query: String): Query<Clients> = searchByName(firmId,
      query) { id, firm_id, first_name, last_name, full_name, email, phone, address, id_verified,
      portal_access_enabled, preferred_language, gdpr_consent_at, created_at, updated_at,
      synced_at ->
    Clients(
      id,
      firm_id,
      first_name,
      last_name,
      full_name,
      email,
      phone,
      address,
      id_verified,
      portal_access_enabled,
      preferred_language,
      gdpr_consent_at,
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
    firstName: String,
    lastName: String,
    fullName: String,
    email: String,
    phone: String?,
    address: String?,
    idVerified: Long,
    portalAccessEnabled: Long,
    preferredLanguage: String,
    gdprConsentAt: Long?,
    createdAt: Long,
    updatedAt: Long,
    syncedAt: Long?,
  ) {
    driver.execute(-1_874_789_579, """
        |INSERT INTO clients VALUES (
        |    ?, ?, ?, ?, ?, ?,
        |    ?, ?, ?, ?,
        |    ?, ?, ?, ?, ?
        |)
        |ON CONFLICT(id) DO UPDATE SET
        |    first_name = excluded.first_name,
        |    last_name  = excluded.last_name,
        |    full_name  = excluded.full_name,
        |    phone      = excluded.phone,
        |    address    = excluded.address,
        |    id_verified = excluded.id_verified,
        |    updated_at = excluded.updated_at,
        |    synced_at  = excluded.synced_at
        """.trimMargin(), 15) {
          bindString(0, id)
          bindString(1, firmId)
          bindString(2, firstName)
          bindString(3, lastName)
          bindString(4, fullName)
          bindString(5, email)
          bindString(6, phone)
          bindString(7, address)
          bindLong(8, idVerified)
          bindLong(9, portalAccessEnabled)
          bindString(10, preferredLanguage)
          bindLong(11, gdprConsentAt)
          bindLong(12, createdAt)
          bindLong(13, updatedAt)
          bindLong(14, syncedAt)
        }
    notifyQueries(-1_874_789_579) { emit ->
      emit("clients")
    }
  }

  private inner class SelectAllByFirmQuery<out T : Any>(
    public val firmId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("clients", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("clients", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-426_891_436,
        """SELECT clients.id, clients.firm_id, clients.first_name, clients.last_name, clients.full_name, clients.email, clients.phone, clients.address, clients.id_verified, clients.portal_access_enabled, clients.preferred_language, clients.gdpr_consent_at, clients.created_at, clients.updated_at, clients.synced_at FROM clients WHERE firm_id = ? ORDER BY last_name ASC""",
        mapper, 1) {
      bindString(0, firmId)
    }

    override fun toString(): String = "Client.sq:selectAllByFirm"
  }

  private inner class SelectByIdQuery<out T : Any>(
    public val id: String,
    public val firmId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("clients", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("clients", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(202_479_092,
        """SELECT clients.id, clients.firm_id, clients.first_name, clients.last_name, clients.full_name, clients.email, clients.phone, clients.address, clients.id_verified, clients.portal_access_enabled, clients.preferred_language, clients.gdpr_consent_at, clients.created_at, clients.updated_at, clients.synced_at FROM clients WHERE id = ? AND firm_id = ? LIMIT 1""",
        mapper, 2) {
      bindString(0, id)
      bindString(1, firmId)
    }

    override fun toString(): String = "Client.sq:selectById"
  }

  private inner class SearchByNameQuery<out T : Any>(
    public val firmId: String,
    public val query: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("clients", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("clients", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-611_503_920, """
    |SELECT clients.id, clients.firm_id, clients.first_name, clients.last_name, clients.full_name, clients.email, clients.phone, clients.address, clients.id_verified, clients.portal_access_enabled, clients.preferred_language, clients.gdpr_consent_at, clients.created_at, clients.updated_at, clients.synced_at FROM clients
    |WHERE firm_id = ?
    |  AND (full_name LIKE '%' || ? || '%' OR email LIKE '%' || ? || '%')
    |ORDER BY last_name ASC
    """.trimMargin(), mapper, 3) {
      bindString(0, firmId)
      bindString(1, query)
      bindString(2, query)
    }

    override fun toString(): String = "Client.sq:searchByName"
  }

  private inner class CountByFirmQuery<out T : Any>(
    public val firmId: String,
    mapper: (SqlCursor) -> T,
  ) : Query<T>(mapper) {
    override fun addListener(listener: Query.Listener) {
      driver.addListener("clients", listener = listener)
    }

    override fun removeListener(listener: Query.Listener) {
      driver.removeListener("clients", listener = listener)
    }

    override fun <R> execute(mapper: (SqlCursor) -> QueryResult<R>): QueryResult<R> =
        driver.executeQuery(-1_058_088_226, """SELECT COUNT(*) FROM clients WHERE firm_id = ?""",
        mapper, 1) {
      bindString(0, firmId)
    }

    override fun toString(): String = "Client.sq:countByFirm"
  }
}
