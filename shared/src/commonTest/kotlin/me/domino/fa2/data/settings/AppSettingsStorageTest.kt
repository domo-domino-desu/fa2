package me.domino.fa2.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.stringPreferencesKey
import ddd.translation.IndexTranslateModel
import ddd.translation.OpenAiTranslationConfig
import ddd.translation.TranslationProvider
import eu.anifantakis.lib.ksafe.KSafe
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import me.domino.fa2.data.local.KeyValueStorage
import me.domino.fa2.data.local.settings.AppSettingsStorage
import okio.FileSystem
import okio.Path.Companion.toPath

class AppSettingsStorageTest {
  @Test
  fun indexTranslateModelDefaultsAndRoundTripsWithoutApiKey() = runTest {
    val test = createTestStorage()
    assertEquals(IndexTranslateModel.NINE_B, test.storage.load().indexTranslateModel)
    for (model in IndexTranslateModel.entries) {
      test.storage.save(
          AppSettings(
              translationProvider = TranslationProvider.INDEX_TRANSLATE,
              indexTranslateModel = model,
          )
      )
      val restored = test.storage.load()
      assertEquals(model, restored.indexTranslateModel)
      assertEquals(TranslationProvider.INDEX_TRANSLATE, restored.translationProvider)
      assertEquals("", restored.openAiTranslationConfig.apiKey)
    }
    test.keyValueStorage.save(AppSettingsStorage.KEY_INDEX_TRANSLATE_MODEL, "unknown-model")
    assertEquals(IndexTranslateModel.NINE_B, test.storage.load().indexTranslateModel)
  }

  @Test
  fun watchRecommendationPageSizeUsesDefaultAndNormalization() = runTest {
    val randomSuffix = Random.nextLong().toString().replace('-', '0')
    val tempPath =
        "${FileSystem.SYSTEM_TEMPORARY_DIRECTORY}/fa2-settings-$randomSuffix.preferences_pb"
            .toPath()
    val dataStore = PreferenceDataStoreFactory.createWithPath(produceFile = { tempPath })
    val keyValueStorage = KeyValueStorage(dataStore)
    val secretVault = KSafe(fileName = "fa2_settings_secret_$randomSuffix")
    val storage = AppSettingsStorage(kv = keyValueStorage, secretVault = secretVault)

    assertEquals(
        AppSettings.defaultWatchRecommendationPageSize,
        storage.load().watchRecommendationPageSize,
    )

    storage.save(AppSettings(watchRecommendationPageSize = 999))

    assertEquals(
        AppSettings.maxWatchRecommendationPageSize,
        storage.load().watchRecommendationPageSize,
    )
  }

  @Test
  fun logLevelUsesInfoByDefault() = runTest {
    val storage = createTestStorage().storage

    assertEquals(LogLevelSetting.Info, storage.load().logLevel)
  }

  @Test
  fun logLevelRoundTripsSupportedValues() = runTest {
    val storage = createTestStorage().storage

    LogLevelSetting.entries.forEach { logLevel ->
      storage.save(AppSettings(logLevel = logLevel))

      assertEquals(logLevel, storage.load().logLevel)
    }
  }

  @Test
  fun logLevelUnknownPersistedValueNormalizesToInfo() = runTest {
    val testStorage = createTestStorage()

    testStorage.keyValueStorage.save(AppSettingsStorage.KEY_LOG_LEVEL, "not-a-level")

    assertEquals(LogLevelSetting.Info, testStorage.storage.load().logLevel)
  }

  @Test
  fun savesOpenAiApiKeyOnlyToSecretVault() = runTest {
    val randomSuffix = Random.nextLong().toString().replace('-', '0')
    val tempPath =
        "${FileSystem.SYSTEM_TEMPORARY_DIRECTORY}/fa2-settings-$randomSuffix.preferences_pb"
            .toPath()
    val dataStore = PreferenceDataStoreFactory.createWithPath(produceFile = { tempPath })
    val keyValueStorage = KeyValueStorage(dataStore)
    val secretVault = KSafe(fileName = "fa2_settings_secret_$randomSuffix")
    val storage = AppSettingsStorage(kv = keyValueStorage, secretVault = secretVault)

    storage.save(
        AppSettings(
            translationProvider = TranslationProvider.OPENAI_COMPATIBLE,
            openAiTranslationConfig =
                OpenAiTranslationConfig(
                    baseUrl = "https://api.openai.com/v1",
                    apiKey = "sk-test-secret",
                    model = "gpt-4o-mini",
                    promptTemplate = "prompt",
                ),
        )
    )

    val legacyValue =
        dataStore.data.first()[stringPreferencesKey(AppSettingsStorage.KEY_OPENAI_API_KEY)]
    assertNull(legacyValue)
    assertEquals(
        "sk-test-secret",
        secretVault.get(AppSettingsStorage.KEY_SECRET_OPENAI_API_KEY, defaultValue = ""),
    )
  }

  @Test
  fun ignoresLegacyDatastoreOpenAiApiKeyWhenSecretVaultIsEmpty() = runTest {
    val randomSuffix = Random.nextLong().toString().replace('-', '0')
    val tempPath =
        "${FileSystem.SYSTEM_TEMPORARY_DIRECTORY}/fa2-settings-$randomSuffix.preferences_pb"
            .toPath()
    val dataStore = PreferenceDataStoreFactory.createWithPath(produceFile = { tempPath })
    val keyValueStorage = KeyValueStorage(dataStore)
    val secretVault = KSafe(fileName = "fa2_settings_secret_$randomSuffix")
    val storage = AppSettingsStorage(kv = keyValueStorage, secretVault = secretVault)

    keyValueStorage.save(AppSettingsStorage.KEY_OPENAI_API_KEY, "legacy-key")

    val loaded = storage.load()

    assertEquals("", loaded.openAiTranslationConfig.apiKey)
    assertNull(secretVault.getKeyInfo(AppSettingsStorage.KEY_SECRET_OPENAI_API_KEY))
  }

  @Test
  fun persistsDownloadSettingsAndAppliesNormalization() = runTest {
    val randomSuffix = Random.nextLong().toString().replace('-', '0')
    val tempPath =
        "${FileSystem.SYSTEM_TEMPORARY_DIRECTORY}/fa2-settings-$randomSuffix.preferences_pb"
            .toPath()
    val dataStore = PreferenceDataStoreFactory.createWithPath(produceFile = { tempPath })
    val keyValueStorage = KeyValueStorage(dataStore)
    val secretVault = KSafe(fileName = "fa2_settings_secret_$randomSuffix")
    val storage = AppSettingsStorage(kv = keyValueStorage, secretVault = secretVault)

    storage.save(
        AppSettings(
            downloadSavePath = " /tmp/fa2-downloads ",
            downloadAllowMediaIndexing = false,
            downloadSubfolderMode = DownloadSubfolderMode.BY_USERNAME,
            downloadFileNameMode = DownloadFileNameMode.CUSTOM,
            downloadCustomFileNameTemplate = " {username}-{title} ",
        )
    )
    val loaded = storage.load()
    assertEquals("/tmp/fa2-downloads", loaded.downloadSavePath)
    assertEquals(false, loaded.downloadAllowMediaIndexing)
    assertEquals(DownloadSubfolderMode.BY_USERNAME, loaded.downloadSubfolderMode)
    assertEquals(DownloadFileNameMode.CUSTOM, loaded.downloadFileNameMode)
    assertEquals("{username}-{title}", loaded.downloadCustomFileNameTemplate)

    storage.save(
        AppSettings(
            downloadFileNameMode = DownloadFileNameMode.CUSTOM,
            downloadCustomFileNameTemplate = "   ",
        )
    )
    assertEquals(
        AppSettings.defaultDownloadCustomFileNameTemplate,
        storage.load().downloadCustomFileNameTemplate,
    )
  }
}

private data class TestAppSettingsStorage(
    val storage: AppSettingsStorage,
    val keyValueStorage: KeyValueStorage,
)

private fun createTestStorage(): TestAppSettingsStorage {
  val randomSuffix = Random.nextLong().toString().replace('-', '0')
  val tempPath =
      "${FileSystem.SYSTEM_TEMPORARY_DIRECTORY}/fa2-settings-$randomSuffix.preferences_pb".toPath()
  val dataStore = PreferenceDataStoreFactory.createWithPath(produceFile = { tempPath })
  val keyValueStorage = KeyValueStorage(dataStore)
  val secretVault = KSafe(fileName = "fa2_settings_secret_$randomSuffix")
  return TestAppSettingsStorage(
      storage = AppSettingsStorage(kv = keyValueStorage, secretVault = secretVault),
      keyValueStorage = keyValueStorage,
  )
}
