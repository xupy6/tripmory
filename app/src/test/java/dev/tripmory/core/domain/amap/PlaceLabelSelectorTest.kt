package dev.tripmory.core.domain.amap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaceLabelSelectorTest {
    @Test
    fun nearestAreaOrPoiWithinRadiusBecomesLabel() {
        val selected = PlaceLabelSelector.select(
            ReverseGeocodeInput(
                province = "云南省",
                city = "大理白族自治州",
                district = "大理市",
                township = "喜洲镇",
                aois = listOf(
                    GeocodeAreaCandidate("喜洲古镇", 120.0),
                    GeocodeAreaCandidate("洱海", 900.0),
                ),
                pois = listOf(
                    GeocodePointCandidate("喜洲古镇停车场", 80.0),
                ),
            ),
        )

        assertEquals("喜洲古镇停车场", selected?.label)
        assertEquals("大理白族自治州", selected?.city)
        assertEquals("大理市", selected?.district)
    }

    @Test
    fun areaWinsEqualDistanceTie() {
        val selected = PlaceLabelSelector.select(
            ReverseGeocodeInput(
                aois = listOf(GeocodeAreaCandidate("某景区", 100.0)),
                pois = listOf(GeocodePointCandidate("某入口", 100.0)),
            ),
        )

        assertEquals("某景区", selected?.label)
    }

    @Test
    fun fallsBackFromTownshipToDistrictToCityToProvince() {
        val base = ReverseGeocodeInput(
            province = "云南省",
            city = "大理白族自治州",
            district = "大理市",
            township = "喜洲镇",
        )
        assertEquals("喜洲镇", PlaceLabelSelector.select(base)?.label)
        assertEquals("大理市", PlaceLabelSelector.select(base.copy(township = " "))?.label)
        assertEquals(
            "大理白族自治州",
            PlaceLabelSelector.select(base.copy(township = null, district = null))?.label,
        )
        assertEquals(
            "云南省",
            PlaceLabelSelector.select(
                base.copy(township = null, district = null, city = null),
            )?.label,
        )
        assertEquals(
            "云南省",
            PlaceLabelSelector.select(
                base.copy(township = null, district = null, city = null),
            )?.city,
        )
    }

    @Test
    fun ignoresCandidatesOutsideReliableRadiusOrWithoutNames() {
        val selected = PlaceLabelSelector.select(
            ReverseGeocodeInput(
                city = "大理白族自治州",
                district = "大理市",
                aois = listOf(GeocodeAreaCandidate("远景区", 500.1)),
                pois = listOf(
                    GeocodePointCandidate("", 10.0),
                    GeocodePointCandidate("未知", null),
                ),
            ),
        )

        assertEquals("大理市", selected?.label)
    }

    @Test
    fun returnsNullWhenNoUsableNameExists() {
        assertNull(
            PlaceLabelSelector.select(
                ReverseGeocodeInput(
                    province = " ",
                    city = "",
                    district = null,
                    township = null,
                ),
            ),
        )
    }

}
