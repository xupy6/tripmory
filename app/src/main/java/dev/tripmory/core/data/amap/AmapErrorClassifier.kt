package dev.tripmory.core.data.amap

import com.amap.api.services.core.AMapException
import dev.tripmory.core.domain.amap.GeocodeFailureKind

object AmapErrorClassifier {
    fun classify(errorCode: Int): GeocodeFailureKind = when (errorCode) {
        AMapException.CODE_AMAP_SIGNATURE_ERROR,
        AMapException.CODE_AMAP_INVALID_USER_KEY,
        AMapException.CODE_AMAP_INVALID_USER_IP,
        AMapException.CODE_AMAP_INVALID_USER_DOMAIN,
        AMapException.CODE_AMAP_INVALID_USER_SCODE,
        AMapException.CODE_AMAP_USERKEY_PLAT_NOMATCH,
        AMapException.CODE_AMAP_NOT_SUPPORT_HTTPS,
        AMapException.CODE_AMAP_INSUFFICIENT_PRIVILEGES,
        AMapException.CODE_AMAP_USER_KEY_RECYCLED,
        -> GeocodeFailureKind.INVALID_KEY

        AMapException.CODE_AMAP_DAILY_QUERY_OVER_LIMIT,
        AMapException.CODE_AMAP_ACCESS_TOO_FREQUENT,
        AMapException.CODE_AMAP_IP_QUERY_OVER_LIMIT,
        -> GeocodeFailureKind.QUOTA

        AMapException.CODE_AMAP_ENGINE_CONNECT_TIMEOUT,
        AMapException.CODE_AMAP_ENGINE_RETURN_TIMEOUT,
        AMapException.CODE_AMAP_CLIENT_SOCKET_TIMEOUT_EXCEPTION,
        -> GeocodeFailureKind.TIMEOUT

        AMapException.CODE_AMAP_CLIENT_ERRORCODE_MISSSING,
        AMapException.CODE_AMAP_CLIENT_ERROR_PROTOCOL,
        AMapException.CODE_AMAP_CLIENT_URL_EXCEPTION,
        AMapException.CODE_AMAP_CLIENT_UNKNOWHOST_EXCEPTION,
        AMapException.CODE_AMAP_CLIENT_NETWORK_EXCEPTION,
        AMapException.CODE_AMAP_CLIENT_IO_EXCEPTION,
        -> GeocodeFailureKind.NETWORK

        AMapException.CODE_AMAP_SERVICE_NOT_AVAILBALE,
        AMapException.CODE_AMAP_ENGINE_RESPONSE_ERROR,
        AMapException.CODE_AMAP_ENGINE_RESPONSE_DATA_ERROR,
        AMapException.CODE_AMAP_SERVICE_UNKNOWN_ERROR,
        AMapException.CODE_AMAP_SERVICE_MAINTENANCE,
        -> GeocodeFailureKind.SERVICE

        else -> GeocodeFailureKind.UNKNOWN
    }
}
