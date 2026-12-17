package gdn.stieglitz.rapport.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTest {
    @Test
    fun `the root decides the destination`() {
        assertEquals(TopLevel.Overview, topLevelOf(listOf(OverviewRoute, ActivityRoute("a"))))
        assertEquals(TopLevel.Settings, topLevelOf(listOf(SettingsRoute)))
    }

    @Test
    fun `an export pushed on the overview selects export`() {
        assertEquals(TopLevel.Export, topLevelOf(listOf(OverviewRoute, ActivityRoute("a"), ExportRoute)))
    }

    @Test
    fun `an empty stack falls back to the overview`() {
        assertEquals(TopLevel.Overview, topLevelOf(emptyList()))
    }
}
