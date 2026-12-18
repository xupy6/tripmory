package dev.tripmory.core.data.amap

import com.amap.api.services.core.AMapException
import dev.tripmory.core.domain.amap.GeocodeFailureKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmapErrorClassifierTest {
    @Test
    fun classifiesPermanentKeyErrors() {
        assertEquals(
            GeocodeFailureKind.INVALID_KEY,
            AmapErrorClassifier.classify(AMapException.CODE_AMAP_INVALID_USER_KEY),
        )
        assertEquals(
            GeocodeFailureKind.INVALID_KEY,
            AmapErrorClassifier.classify(AMapException.CODE_AMAP_USERKEY_PLAT_NOMATCH),
        )
    }

    @Test
    fun classifiesQuotaAndNetworkErrors() {
        assertEquals(
            GeocodeFailureKind.QUOTA,
            AmapErrorClassifier.classify(AMapException.CODE_AMAP_DAILY_QUERY_OVER_LIMIT),
        )
        assertEquals(
            GeocodeFailureKind.TIMEOUT,
            AmapErrorClassifier.classify(AMapException.CODE_AMAP_ENGINE_CONNECT_TIMEOUT),
        )
        assertEquals(
            GeocodeFailureKind.NETWORK,
            AmapErrorClassifier.classify(AMapException.CODE_AMAP_CLIENT_NETWORK_EXCEPTION),
        )
        assertTrue(GeocodeFailureKind.NETWORK.retryable)
        assertFalse(GeocodeFailureKind.INVALID_KEY.retryable)
        assertFalse(GeocodeFailureKind.QUOTA.retryable)
    }
}
