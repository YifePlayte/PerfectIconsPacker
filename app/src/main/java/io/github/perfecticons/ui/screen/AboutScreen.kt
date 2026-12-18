@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package io.github.perfecticons.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.perfecticons.BuildConfig
import io.github.perfecticons.R
import io.github.perfecticons.ui.component.BackIcon
import io.github.perfecticons.ui.component.BlurredBar
import io.github.perfecticons.ui.component.effect.BgEffectBackground
import io.github.perfecticons.ui.component.pageContentPadding
import io.github.perfecticons.ui.component.pageScrollModifiers
import io.github.perfecticons.ui.component.rememberAppIconThumb
import io.github.perfecticons.ui.component.rememberBlurBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardColors
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.VerticalScrollBar
import top.yukonga.miuix.kmp.basic.rememberScrollBarAdapter
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode

private const val SOURCE_URL = "https://github.com/YifePlayte/PerfectIconsPacker"
private const val ICON_REPO_URL = "https://github.com/pzcn/Perfect-Icons-Completion-Project"
private const val LICENSE_URL = "https://github.com/YifePlayte/PerfectIconsPacker/blob/main/LICENSE"
private const val QQ_GROUP_KEY = "_92-RGlaiz3Xm-9i8O3USqTSg29EYg44"
private const val QQ_GROUP_URL = "https://qm.qq.com/cgi-bin/qm/qr?k=$QQ_GROUP_KEY"
private const val TELEGRAM_CHANNEL_URL = "https://t.me/miuiicons"
private const val TELEGRAM_GROUP_URL = "https://t.me/miui_icons_dev"

/**
 * Opens the group join card straight in QQ via the official join-group scheme;
 * falls back to the qm.qq.com page when QQ is not installed.
 */
private fun openQQGroup(context: Context, fallback: () -> Unit) {
    val target = "http://qm.qq.com/cgi-bin/qm/qr" +
        "?from=app&p=android&jump_from=webapi&k=$QQ_GROUP_KEY"
    val intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("mqqopensdkapi://bizAgent/qm/qr?url=" + Uri.encode(target)),
    )
    if (runCatching { context.startActivity(intent) }.isFailure) {
        fallback()
    }
}

/**
 * About page in the miuix Example's About layout: animated OS3 gradient
 * background, a fixed hero logo that fades and shrinks as the list scrolls
 * over it, link/contact cards, and contributor credits carried over from the
 * original Perfect-Icons-APP about dialog.
 */
@Composable
fun AboutScreen(
    padding: PaddingValues,
    onBack: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val backdrop = rememberBlurBackdrop()
    val lazyListState = rememberLazyListState()
    val scrollProgress by remember(lazyListState) {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                else -> {
                    val spacer = lazyListState.layoutInfo.visibleItemsInfo
                        .firstOrNull { it.key == "logoSpacer" }
                    if (spacer != null && spacer.size > 0) {
                        (lazyListState.firstVisibleItemScrollOffset.toFloat() / spacer.size)
                            .coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                }
            }
        }
    }
    val showTitle by remember {
        derivedStateOf { scrollProgress >= 0.45f }
    }
    val titleAlpha by animateFloatAsState(
        targetValue = if (showTitle) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "aboutTitleAlpha",
    )
    val titleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = titleAlpha)
    val collapsed = scrollProgress >= 1f
    val blurActive = backdrop != null && collapsed
    val barColor = when {
        blurActive -> Color.Transparent
        collapsed -> MiuixTheme.colorScheme.surface
        else -> Color.Transparent
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BlurredBar(backdrop = if (blurActive) backdrop else null) {
                SmallTopAppBar(
                    title = stringResource(R.string.about_title),
                    color = barColor,
                    titleColor = titleColor,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = { BackIcon(onClick = onBack) },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = if (backdrop != null) {
                Modifier
                    .fillMaxSize()
                    .layerBackdrop(backdrop)
            } else {
                Modifier.fillMaxSize()
            },
        ) {
            AboutContent(
                scrollPadding = pageContentPadding(innerPadding, padding),
                logoPadding = pageContentPadding(innerPadding, padding, extraTop = 40.dp),
                scrollBehavior = scrollBehavior,
                lazyListState = lazyListState,
                scrollProgressProvider = { scrollProgress },
            )
        }
    }
}

@Composable
private fun AboutContent(
    scrollPadding: PaddingValues,
    logoPadding: PaddingValues,
    scrollBehavior: ScrollBehavior,
    lazyListState: LazyListState,
    scrollProgressProvider: () -> Float,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val appIcon = rememberAppIconThumb(context.packageName, 88.dp)
    val titleBackdrop = rememberBlurBackdrop()
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val logoBlend = remember(isDark) {
        if (isDark) {
            listOf(
                BlendColorEntry(Color(0xe6a1a1a1), BlurBlendMode.ColorDodge),
                BlendColorEntry(Color(0x4de6e6e6), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af500), BlurBlendMode.Lab),
            )
        } else {
            listOf(
                BlendColorEntry(Color(0xcc4a4a4a), BlurBlendMode.ColorBurn),
                BlendColorEntry(Color(0xff4f4f4f), BlurBlendMode.LinearLight),
                BlendColorEntry(Color(0xff1af200), BlurBlendMode.Lab),
            )
        }
    }
    val cardColors = glassCardColors()
    val logoContentPadding = remember(logoPadding) {
        object : PaddingValues by logoPadding {
            override fun calculateTopPadding() = logoPadding.calculateTopPadding() + 52.dp
            override fun calculateBottomPadding() = 0.dp
        }
    }
    val logoHeightPx = remember { mutableIntStateOf(0) }
    val contributorGroups = listOf(
        stringResource(R.string.about_team) to stringResource(R.string.about_team_members),
        stringResource(R.string.about_makers) to stringResource(R.string.about_makers_members),
        stringResource(R.string.about_supporters) to stringResource(R.string.about_supporters_members),
    )

    BgEffectBackground(
        modifier = Modifier.fillMaxSize(),
        bgModifier = if (titleBackdrop != null) {
            Modifier.layerBackdrop(titleBackdrop)
        } else {
            Modifier
        },
        isFullSize = true,
        alpha = { 1f - scrollProgressProvider() },
    ) {
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(logoContentPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(88.dp)
                            .graphicsLayer {
                                val progress = ((scrollProgressProvider() - 0.35f) / 0.15f)
                                    .coerceIn(0f, 1f)
                                alpha = 1f - progress
                                scaleX = 1f - progress * 0.05f
                                scaleY = 1f - progress * 0.05f
                            }
                            .clip(RoundedCornerShape(24.dp))
                            .background(colorResource(R.color.ic_launcher_background)),
                    ) {
                        if (appIcon != null) {
                            Image(
                                bitmap = appIcon,
                                contentDescription = null,
                                modifier = Modifier.size(88.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.about_app_name),
                        modifier = Modifier
                            .padding(top = 12.dp, bottom = 5.dp)
                            .graphicsLayer {
                                val progress = ((scrollProgressProvider() - 0.20f) / 0.15f)
                                    .coerceIn(0f, 1f)
                                alpha = 1f - progress
                                scaleX = 1f - progress * 0.05f
                                scaleY = 1f - progress * 0.05f
                            }
                            .then(
                                if (titleBackdrop != null) {
                                    Modifier.textureBlur(
                                        backdrop = titleBackdrop,
                                        shape = RoundedCornerShape(16.dp),
                                        blurRadius = 100f,
                                        noiseCoefficient = BlurDefaults.NoiseCoefficient,
                                        colors = BlurDefaults.blurColors(blendColors = logoBlend),
                                        contentBlendMode = ComposeBlendMode.DstIn,
                                    )
                                } else {
                                    Modifier
                                },
                            ),
                        color = MiuixTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        fontSize = 35.sp,
                    )
                    Text(
                        text = stringResource(
                            R.string.about_version,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val progress = ((scrollProgressProvider() - 0.05f) / 0.15f)
                                    .coerceIn(0f, 1f)
                                alpha = 1f - progress
                                scaleX = 1f - progress * 0.05f
                                scaleY = 1f - progress * 0.05f
                            },
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier.pageScrollModifiers(scrollBehavior),
                        contentPadding = scrollPadding,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item(key = "logoSpacer") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .layout { measurable, constraints ->
                                        val totalHeight = (
                                            logoHeightPx.intValue -
                                                scrollPadding.calculateTopPadding().roundToPx() +
                                                126.dp.roundToPx()
                                            ).coerceAtLeast(0)
                                        val placeable = measurable.measure(
                                            constraints.copy(
                                                minHeight = totalHeight,
                                                maxHeight = totalHeight,
                                            ),
                                        )
                                        layout(placeable.width, placeable.height) {
                                            placeable.place(0, 0)
                                        }
                                    },
                            )
                        }
                        item(key = "links") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cardColors,
                                ) {
                                    LinkRow(
                                        title = stringResource(R.string.about_source),
                                        trailing = "GitHub",
                                        onClick = { uriHandler.openUri(SOURCE_URL) },
                                    )
                                    LinkRow(
                                        title = stringResource(R.string.about_icon_repo),
                                        trailing = "GitHub",
                                        onClick = { uriHandler.openUri(ICON_REPO_URL) },
                                    )
                                }
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = cardColors,
                                ) {
                                    LinkRow(
                                        title = stringResource(R.string.about_license),
                                        trailing = "GPL-3.0",
                                        onClick = { uriHandler.openUri(LICENSE_URL) },
                                    )
                                }
                            }
                        }
                        item(key = "contact") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = cardColors,
                            ) {
                                LinkRow(
                                    title = stringResource(R.string.about_qq_group),
                                    trailing = stringResource(R.string.about_qq_group_value),
                                    onClick = {
                                        openQQGroup(context) { uriHandler.openUri(QQ_GROUP_URL) }
                                    },
                                )
                                LinkRow(
                                    title = stringResource(R.string.about_telegram_channel),
                                    trailing = stringResource(R.string.about_telegram_channel_value),
                                    onClick = { uriHandler.openUri(TELEGRAM_CHANNEL_URL) },
                                )
                                LinkRow(
                                    title = stringResource(R.string.about_telegram_group),
                                    trailing = stringResource(R.string.about_telegram_group_value),
                                    onClick = { uriHandler.openUri(TELEGRAM_GROUP_URL) },
                                )
                            }
                        }
                        item(key = "contributors") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                insideMargin = PaddingValues(16.dp),
                                colors = cardColors,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    contributorGroups.forEach { (title, members) ->
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = title,
                                                fontSize = MiuixTheme.textStyles.headline1.fontSize,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            Text(
                                                text = members,
                                                style = MiuixTheme.textStyles.body2,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item(key = "bottomSpacer") {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                    VerticalScrollBar(
                        adapter = rememberScrollBarAdapter(lazyListState),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight(),
                        trackPadding = scrollPadding,
                    )
                }
            },
        ) { measurables, constraints ->
            val relaxed = constraints.copy(minWidth = 0, minHeight = 0)
            val logoPlaceable = measurables[0].measure(relaxed)
            if (logoHeightPx.intValue != logoPlaceable.height) {
                logoHeightPx.intValue = logoPlaceable.height
            }
            val listPlaceable = measurables[1].measure(relaxed)
            val width = constraints.constrainWidth(maxOf(logoPlaceable.width, listPlaceable.width))
            val height = constraints.constrainHeight(maxOf(logoPlaceable.height, listPlaceable.height))
            layout(width, height) {
                logoPlaceable.placeRelative(0, 0)
                listPlaceable.placeRelative(0, 0)
            }
        }
    }
}

/**
 * Translucent card fill matching the miuix Example's GlassCard so the animated
 * background stays visible through the groups.
 */
@Composable
private fun glassCardColors(): CardColors {
    val scheme = MiuixTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f
    val color = when {
        MiuixTheme.isDynamicColor -> if (isDark) {
            lerp(scheme.onSurfaceContainer, scheme.secondaryContainer, 0.30f).copy(alpha = 0.12f)
        } else {
            lerp(scheme.background, scheme.secondaryContainer, 0.32f).copy(alpha = 0.62f)
        }

        isDark -> scheme.onSurfaceContainer.copy(alpha = 0x14 / 255f)
        else -> scheme.surfaceContainer.copy(alpha = 0x8C / 255f)
    }
    return CardDefaults.defaultColors(color = color)
}

@Composable
private fun LinkRow(
    title: String,
    trailing: String,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        endActions = {
            Text(
                text = trailing,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        },
        onClick = onClick,
    )
}
