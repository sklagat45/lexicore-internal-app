package com.lexcore.shared.local.db

import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlSchema
import com.lexcore.shared.local.db.shared.newInstance
import com.lexcore.shared.local.db.shared.schema
import kotlin.Unit

public interface LexCoreDatabase : Transacter {
  public val caseQueries: CaseQueries

  public val clientQueries: ClientQueries

  public val messageQueries: MessageQueries

  public companion object {
    public val Schema: SqlSchema<QueryResult.Value<Unit>>
      get() = LexCoreDatabase::class.schema

    public operator fun invoke(driver: SqlDriver): LexCoreDatabase =
        LexCoreDatabase::class.newInstance(driver)
  }
}
