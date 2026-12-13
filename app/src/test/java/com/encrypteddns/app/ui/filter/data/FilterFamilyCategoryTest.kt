package com.encrypteddns.app.ui.filter.data

import com.encrypteddns.app.data.entities.FilterList
import org.junit.Assert.assertEquals
import org.junit.Test

class FilterFamilyCategoryTest {

    private fun filter(name: String, category: String = "other", url: String = "https://example.com/list.txt") =
        FilterList(
            id = 1,
            name = name,
            url = url,
            category = category,
            isBuiltIn = true,
            isEnabled = false
        )

    @Test
    fun `family category is recognised case insensitively`() {
        assertEquals(FilterCategoryTab.FAMILY, filter("Bundled lists", category = "family").resolvedCategory())
        assertEquals(FilterCategoryTab.FAMILY, filter("Bundled lists", category = "FAMILY").resolvedCategory())
    }

    @Test
    fun `content blocking names land in the family tab`() {
        listOf(
            "HaGeZi NSFW Adult",
            "HaGeZi Gambling",
            "HaGeZi Anti-Piracy",
            "StevenBlack Adult",
            "StevenBlack Gambling"
        ).forEach { name ->
            assertEquals(name, FilterCategoryTab.FAMILY, filter(name).resolvedCategory())
        }
        // The bundled list carries the family category even though its name mentions scams.
        assertEquals(
            FilterCategoryTab.FAMILY,
            filter("HaGeZi Fake & Scam", category = "family").resolvedCategory()
        )
    }

    @Test
    fun `security and ads lists keep their own tabs`() {
        assertEquals(FilterCategoryTab.SECURITY, filter("HaGeZi Threat Intelligence mini", "security").resolvedCategory())
        assertEquals(FilterCategoryTab.SECURITY, filter("Phishing URL Blocklist", "security").resolvedCategory())
        assertEquals(FilterCategoryTab.ADS, filter("HaGeZi Multi PRO mini", "ads").resolvedCategory())
        assertEquals(FilterCategoryTab.PRIVACY, filter("HaGeZi URL Shortener", "privacy").resolvedCategory())
        assertEquals(FilterCategoryTab.SOCIAL, filter("HaGeZi Social Networks", "social").resolvedCategory())
    }
}
