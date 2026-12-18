package dev.tripmory.core.data.amap

import android.content.Context
import com.amap.api.maps.MapsInitializer
import com.amap.apis.utils.core.api.AMapUtilCoreApi
import com.amap.api.services.core.ServiceSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.tripmory.core.data.settings.AmapSettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class AmapInitResult {
    READY,
    NOT_READY,
    NEEDS_RESTART,
    FAILED,
}

/**
 * Per-process AMap Map + Search SDK initialization. Privacy agreement is
 * applied to both SDKs before setting the key and before any MapView or
 * GeocodeSearch is created. A changed key requires a process restart because
 * in-process re-initialization was not verified in a device spike (see
 * ADR-0002).
 */
@Singleton
class AmapSdkInitializer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val amapSettingsRepository: AmapSettingsRepository,
) {
    private val mutex = Mutex()
    private var initializedKey: String? = null

    suspend fun ensureInitialized(): AmapInitResult = mutex.withLock {
        if (!amapSettingsRepository.isReady()) return@withLock AmapInitResult.NOT_READY
        val key = amapSettingsRepository.apiKey() ?: return@withLock AmapInitResult.NOT_READY
        if (initializedKey == key) return@withLock AmapInitResult.READY
        if (initializedKey != null) return@withLock AmapInitResult.NEEDS_RESTART

        try {
            ServiceSettings.updatePrivacyShow(context, true, true)
            ServiceSettings.updatePrivacyAgree(context, true)
            MapsInitializer.updatePrivacyShow(context, true, true)
            MapsInitializer.updatePrivacyAgree(context, true)
            // Minimal collection option documented in ADR-0002; best-effort.
            AMapUtilCoreApi.setCollectInfoEnable(false)
            // MapsInitializer.setApiKey stores the key in the Map SDK's global
            // context. Without initialize() that context is null and the key
            // call silently does nothing, leaving MapView blank.
            MapsInitializer.initialize(context)
            ServiceSettings.getInstance().setApiKey(key)
            MapsInitializer.setApiKey(key)
            initializedKey = key
            AmapInitResult.READY
        } catch (_: Exception) {
            AmapInitResult.FAILED
        }
    }
}
