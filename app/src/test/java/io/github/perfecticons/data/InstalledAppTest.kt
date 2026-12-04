package io.github.perfecticons.data

import io.github.perfecticons.data.apps.InstalledApp
import io.github.perfecticons.data.apps.LaunchEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class InstalledAppTest {

    private fun app(
        iconActivities: List<LaunchEntry> = emptyList(),
    ) = InstalledApp(
        packageName = "com.test",
        label = "Test",
        entries = listOf(LaunchEntry("com.test.MainActivity")),
        iconActivities = iconActivities,
    )

    @Test
    fun `launcher ids stay limited to home-screen entries`() {
        val ids = app(
            iconActivities = listOf(
                LaunchEntry("com.test.SettingsActivity"),
            ),
        ).launcherIds.map { it.id }

        assertEquals(listOf("com.test", "com.test.MainActivity"), ids)
    }

    @Test
    fun `suggested ids append icon-bearing activities after launcher entries`() {
        val ids = app(
            iconActivities = listOf(
                LaunchEntry("com.test.SettingsActivity"),
                LaunchEntry("com.other.SharedActivity"),
            ),
        ).suggestedIds.map { it.id }

        assertEquals(
            listOf(
                "com.test",
                "com.test.MainActivity",
                "com.test.SettingsActivity",
                "com.test#com.other.SharedActivity",
            ),
            ids,
        )
    }

    @Test
    fun `suggested ids keep every launcher id as an unchanged prefix`() {
        val target = app(
            iconActivities = listOf(
                LaunchEntry("com.test.SettingsActivity"),
            ),
        )

        assertEquals(
            target.launcherIds,
            target.suggestedIds.take(target.launcherIds.size),
        )
    }

    @Test
    fun `suggested ids drop duplicates`() {
        val ids = app(
            iconActivities = listOf(
                LaunchEntry("com.test.MainActivity"),
                LaunchEntry("com.test.MainActivity"),
            ),
        ).suggestedIds.map { it.id }

        assertEquals(listOf("com.test", "com.test.MainActivity"), ids)
    }
}
