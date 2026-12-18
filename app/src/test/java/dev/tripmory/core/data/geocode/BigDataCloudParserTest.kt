package dev.tripmory.core.data.geocode

import dev.tripmory.core.domain.amap.GeocodeOutcome
import dev.tripmory.core.domain.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BigDataCloudParserTest {
    private val point = GeoPoint(latitude = 31.8976, longitude = 118.8265)

    @Test
    fun `uses the most specific administrative name as label`() {
        val outcome = BigDataCloudParser.parse(
            """
            {
              "city": "南京市",
              "locality": "江寧區",
              "principalSubdivision": "江苏省",
              "countryName": "中华人民共和国",
              "localityInfo": {
                "administrative": [
                  {"adminLevel": 2, "name": "中华人民共和国"},
                  {"adminLevel": 4, "name": "江苏省"},
                  {"adminLevel": 5, "name": "南京市"},
                  {"adminLevel": 6, "name": "江寧區"},
                  {"adminLevel": 8, "name": "秣陵街道"}
                ]
              }
            }
            """.trimIndent(),
            point,
        )
        val success = outcome as GeocodeOutcome.Success
        assertEquals("秣陵街道", success.place.label)
        assertEquals("南京市", success.place.city)
        assertEquals("江寧區", success.place.district)
    }

    @Test
    fun `falls back to locality then city and never invents a name`() {
        val outcome = BigDataCloudParser.parse(
            """
            {
              "city": "南京市",
              "locality": "秦淮區",
              "principalSubdivision": "江苏省",
              "countryName": "中华人民共和国"
            }
            """.trimIndent(),
            point,
        )
        val success = outcome as GeocodeOutcome.Success
        assertEquals("秦淮區", success.place.label)
        assertEquals("南京市", success.place.city)

        val empty = BigDataCloudParser.parse("{}", point)
        assertTrue(empty is GeocodeOutcome.Failure)
    }
}
