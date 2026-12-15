package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.model.AgreementCategory
import com.example.model.AgreementClause
import com.example.model.AgreementRecord
import com.example.model.AgreementStatus
import com.example.model.DigitalSeal
import com.example.model.LocalizedTranslation
import com.example.model.RiskFinding
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "agreements")
data class AgreementEntity(
  @PrimaryKey val id: String,
  val title: String,
  val category: String,
  val partyAName: String,
  val partyBName: String,
  val locationCity: String,
  val amountInr: String,
  val status: String,
  val plainEnglishSummary: String,
  val clausesJson: String,
  val rawText: String,
  val riskFindingsJson: String,
  val translationsJson: String,
  val sealJson: String?,
  val sourceType: String,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
)

class AgreeConverters {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

  private val clausesType = Types.newParameterizedType(List::class.java, AgreementClause::class.java)
  private val clausesAdapter = moshi.adapter<List<AgreementClause>>(clausesType)

  private val risksType = Types.newParameterizedType(List::class.java, RiskFinding::class.java)
  private val risksAdapter = moshi.adapter<List<RiskFinding>>(risksType)

  private val translationsType = Types.newParameterizedType(
    Map::class.java,
    String::class.java,
    LocalizedTranslation::class.java,
  )
  private val translationsAdapter = moshi.adapter<Map<String, LocalizedTranslation>>(translationsType)

  private val sealAdapter = moshi.adapter(DigitalSeal::class.java)

  @TypeConverter
  fun encodeClauses(clauses: List<AgreementClause>): String = clausesAdapter.toJson(clauses)

  @TypeConverter
  fun decodeClauses(json: String): List<AgreementClause> =
    runCatching { clausesAdapter.fromJson(json) }.getOrNull().orEmpty()

  @TypeConverter
  fun encodeRisks(risks: List<RiskFinding>): String = risksAdapter.toJson(risks)

  @TypeConverter
  fun decodeRisks(json: String): List<RiskFinding> =
    runCatching { risksAdapter.fromJson(json) }.getOrNull().orEmpty()

  @TypeConverter
  fun encodeTranslations(map: Map<String, LocalizedTranslation>): String =
    translationsAdapter.toJson(map)

  @TypeConverter
  fun decodeTranslations(json: String): Map<String, LocalizedTranslation> =
    runCatching { translationsAdapter.fromJson(json) }.getOrNull().orEmpty()

  @TypeConverter
  fun encodeSeal(seal: DigitalSeal?): String? = seal?.let { sealAdapter.toJson(it) }

  @TypeConverter
  fun decodeSeal(json: String?): DigitalSeal? =
    json?.let { runCatching { sealAdapter.fromJson(it) }.getOrNull() }
}

private val sharedConverters = AgreeConverters()

fun AgreementEntity.toDomain(): AgreementRecord =
  AgreementRecord(
    id = id,
    title = title,
    category = AgreementCategory.fromName(category),
    partyAName = partyAName,
    partyBName = partyBName,
    locationCity = locationCity,
    amountInr = amountInr,
    status = AgreementStatus.fromName(status),
    plainEnglishSummary = plainEnglishSummary,
    clauses = sharedConverters.decodeClauses(clausesJson),
    rawText = rawText,
    riskFindings = sharedConverters.decodeRisks(riskFindingsJson),
    translations = sharedConverters.decodeTranslations(translationsJson),
    seal = sharedConverters.decodeSeal(sealJson),
    sourceType = sourceType,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
  )

fun AgreementRecord.toEntity(): AgreementEntity =
  AgreementEntity(
    id = id,
    title = title,
    category = category.name,
    partyAName = partyAName,
    partyBName = partyBName,
    locationCity = locationCity,
    amountInr = amountInr,
    status = status.name,
    plainEnglishSummary = plainEnglishSummary,
    clausesJson = sharedConverters.encodeClauses(clauses),
    rawText = rawText,
    riskFindingsJson = sharedConverters.encodeRisks(riskFindings),
    translationsJson = sharedConverters.encodeTranslations(translations),
    sealJson = sharedConverters.encodeSeal(seal),
    sourceType = sourceType,
    createdAtMillis = createdAtMillis,
    updatedAtMillis = updatedAtMillis,
  )

@Dao
interface AgreementDao {
  @Query("SELECT * FROM agreements ORDER BY updatedAtMillis DESC")
  fun observeAll(): Flow<List<AgreementEntity>>

  @Query("SELECT * FROM agreements WHERE id = :id LIMIT 1")
  fun observeById(id: String): Flow<AgreementEntity?>

  @Query("SELECT * FROM agreements WHERE id = :id LIMIT 1")
  suspend fun getById(id: String): AgreementEntity?

  @Query("SELECT COUNT(*) FROM agreements")
  suspend fun count(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entity: AgreementEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entities: List<AgreementEntity>)

  @Query("DELETE FROM agreements WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Database(entities = [AgreementEntity::class], version = 1, exportSchema = false)
abstract class AgreeAiDatabase : RoomDatabase() {
  abstract fun agreementDao(): AgreementDao

  companion object {
    @Volatile
    private var INSTANCE: AgreeAiDatabase? = null

    fun getInstance(context: Context): AgreeAiDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AgreeAiDatabase::class.java,
          "agreeai_vault.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}

class AgreementVaultRepository(private val dao: AgreementDao) {
  fun observeAll(): Flow<List<AgreementRecord>> =
    dao.observeAll().map { list -> list.map { it.toDomain() } }

  fun observeById(id: String): Flow<AgreementRecord?> =
    dao.observeById(id).map { it?.toDomain() }

  suspend fun getById(id: String): AgreementRecord? = dao.getById(id)?.toDomain()

  suspend fun save(record: AgreementRecord) {
    dao.upsert(record.toEntity())
  }

  suspend fun delete(id: String) {
    dao.deleteById(id)
  }

  suspend fun seedIfEmpty() {
    if (dao.count() == 0) {
      dao.upsertAll(TemplateCatalog.initialSeedAgreements().map { it.toEntity() })
    }
  }
}
