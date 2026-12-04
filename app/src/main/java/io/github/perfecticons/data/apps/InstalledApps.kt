package io.github.perfecticons.data.apps

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import io.github.perfecticons.domain.model.IconId

/** One component that can own an icon of its own. */
data class LaunchEntry(
    val className: String?,
    /**
     * Whether this component declares an icon that differs from the application
     * icon. Apps that switch their home-screen icon do it by enabling an alias
     * that carries a distinct icon, so these are the entries a user is most
     * likely looking for.
     */
    val hasOwnIcon: Boolean = false,
)

data class InstalledApp(
    val packageName: String,
    val label: String,
    /** Components that can appear on the home screen. */
    val entries: List<LaunchEntry>,
    /**
     * Activities and aliases that declare their own icon but have no launcher
     * entry. They never appear on the home screen, yet the theme can target
     * their ids separately.
     */
    val iconActivities: List<LaunchEntry> = emptyList(),
    val isSystem: Boolean = false,
    val firstInstallTime: Long = 0L,
) {
    /** One selectable id plus the component it stands for. */
    data class SuggestedId(
        val id: String,
        val packageName: String,
        val className: String?,
    )

    /** Launcher entries only: what a preview can actually show on the home screen. */
    val launcherIds: List<SuggestedId>
        get() = listOf(SuggestedId(packageName, packageName, null)) + idsOf(entries)

    /**
     * Every id the add flow offers: the launcher entries plus activities that
     * declare an icon of their own. Launcher entries stay even without one,
     * because they are still real home-screen targets.
     */
    val suggestedIds: List<SuggestedId>
        get() {
            val launcher = launcherIds
            val taken = launcher.mapTo(HashSet()) { it.id }
            return launcher + idsOf(iconActivities).filterNot { it.id in taken }
        }

    private fun idsOf(entries: List<LaunchEntry>): List<SuggestedId> =
        entries.mapNotNull { entry ->
            val id = IconId.resolve(packageName, entry.className)
            // The package entry already stands for a component whose id resolves
            // to the package name.
            if (id == packageName) null else SuggestedId(id, packageName, entry.className)
        }.distinctBy { it.id }
}

/**
 * Lists apps that can own an icon id: every app with a launcher entry, plus the
 * apps that have no launcher entry but declare activities with their own icon.
 *
 * Activity aliases are included because launchers treat them as separate
 * entries with their own icon identifiers. Disabled components are collected
 * too: apps switch their launcher icon by flipping an alias between enabled and
 * disabled (`setComponentEnabledSetting`), so a currently disabled alias is
 * still a launcher entry. Duolingo ships 211 of them, one per seasonal or
 * streak-saver icon, and any of them can be on the home screen after the app
 * flips it.
 *
 * Listing packages that never appear on the home screen needs package
 * visibility. On HyperOS that is MIUI's own "read app list" permission on top of
 * `QUERY_ALL_PACKAGES`; without it the platform returns only this app itself and
 * the scan degrades to the launcher entries.
 */
class InstalledApps(private val context: Context) {

    /**
     * Every app the add flow offers: launcher apps plus packages whose
     * activities declare an icon of their own.
     */
    fun load(): List<InstalledApp> = load(includeIconActivities = true)

    /**
     * Launcher entries only, without enumerating installed packages. Used where
     * only home-screen ids matter and a full package scan would be wasted work,
     * such as preview ordering during a build.
     */
    fun loadLauncherEntries(): List<InstalledApp> = load(includeIconActivities = false)

    private fun load(includeIconActivities: Boolean): List<InstalledApp> {
        val manager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launcherByPackage = manager.queryIntentActivities(
            intent,
            PackageManager.MATCH_ALL or PackageManager.MATCH_DISABLED_COMPONENTS,
        )
            .filter {
                it.activityInfo != null && it.activityInfo.packageName != context.packageName
            }
            .groupBy { it.activityInfo.packageName }

        val packageNames = LinkedHashSet<String>(launcherByPackage.keys)
        if (includeIconActivities) {
            // Ignored when the platform hides installed packages: the set then
            // stays on the launcher apps, which <queries> makes visible.
            manager.getInstalledApplications(0).mapTo(packageNames) { it.packageName }
        }
        packageNames.remove(context.packageName)

        return packageNames
            .mapNotNull { packageName ->
                val launcherInfos = launcherByPackage[packageName].orEmpty()
                val packageInfo = packageInfo(manager, packageName, includeIconActivities)
                val applicationInfo = packageInfo?.applicationInfo
                // ResolveInfo.loadLabel() prefers the entry's own android:label, so
                // one leftover activity can rename the whole app: mijia ships
                // BlockCanary's DisplayActivity with a launcher filter and its own
                // "Blocks" label, which then wins over the <application> label.
                // Read the application label instead; well-behaved entries leave
                // android:label unset and resolve to it anyway.
                val label = applicationInfo
                    ?.let { manager.getApplicationLabel(it).toString() }
                    ?.takeIf { it.isNotBlank() }
                    ?: launcherInfos.firstOrNull()?.loadLabel(manager)?.toString()
                    ?: packageName
                val appIconRes = applicationInfo?.icon ?: 0
                val entries = launcherInfos
                    .map { info ->
                        LaunchEntry(
                            className = info.activityInfo.name,
                            // An alias that names a different icon resource than
                            // the application is one the app enables to switch the
                            // home-screen icon; a shared resource is just the app
                            // icon restated.
                            hasOwnIcon = info.activityInfo.icon != 0 &&
                                info.activityInfo.icon != appIconRes,
                        )
                    }
                    .distinctBy { it.className }
                    // Entries with their own icon first: those are the ones an
                    // icon-switching app can actually put on the home screen.
                    .sortedWith(compareByDescending<LaunchEntry> { it.hasOwnIcon }
                        .thenBy { it.className })
                val iconActivities = if (includeIconActivities) {
                    iconActivities(
                        packageInfo = packageInfo,
                        appIconRes = appIconRes,
                        launcherClassNames = launcherInfos
                            .mapTo(HashSet()) { it.activityInfo.name },
                    )
                } else {
                    emptyList()
                }
                // A package with neither a launcher entry nor an icon-bearing
                // activity has nothing to offer.
                if (entries.isEmpty() && iconActivities.isEmpty()) {
                    return@mapNotNull null
                }
                InstalledApp(
                    packageName = packageName,
                    label = label,
                    entries = entries,
                    iconActivities = iconActivities,
                    isSystem = applicationInfo != null &&
                        applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                    firstInstallTime = packageInfo?.firstInstallTime ?: 0L,
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Package info for one package. Activities are only requested when the
     * caller needs them, and disabled components are included so aliases an app
     * has flipped off are still reported. Null when the package is hidden from
     * this app, which also means package enumeration is not permitted.
     */
    private fun packageInfo(
        manager: PackageManager,
        packageName: String,
        withActivities: Boolean,
    ): PackageInfo? = runCatching {
        val flags = if (withActivities) {
            PackageManager.GET_ACTIVITIES or PackageManager.MATCH_DISABLED_COMPONENTS
        } else {
            0
        }
        manager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
    }.getOrNull()

    /**
     * Activities and aliases that declare an icon but are not launcher entries.
     * Components without `android:icon` are skipped: they inherit the application
     * icon, so writing their id would duplicate the package entry.
     */
    private fun iconActivities(
        packageInfo: PackageInfo?,
        appIconRes: Int,
        launcherClassNames: Set<String>,
    ): List<LaunchEntry> {
        val packageName = packageInfo?.packageName ?: return emptyList()
        return packageInfo.activities
            .orEmpty()
            .filter { it.packageName == packageName && it.icon != 0 }
            .filter { it.name !in launcherClassNames }
            // Components whose icon differs from the application icon are the
            // ones a theme can visibly change; list them before the rest, the
            // same way launcher entries are ordered.
            .sortedWith(compareByDescending<ActivityInfo> { it.icon != appIconRes }
                .thenBy { it.name })
            .map { info: ActivityInfo ->
                LaunchEntry(
                    className = info.name,
                    hasOwnIcon = info.icon != appIconRes,
                )
            }
    }
}
