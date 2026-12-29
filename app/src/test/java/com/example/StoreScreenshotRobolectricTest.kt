package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import com.example.data.CoolOffItem
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.data.UserSettings
import com.example.domain.SupporterThemeStyle
import com.example.ui.CoolOffTab
import com.example.ui.CoolOffUiState
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.CoolOffTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xxhdpi")
class StoreScreenshotRobolectricTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<ComponentActivity>()

  private val shouldWriteScreenshots: Boolean
    get() = System.getenv("GENERATE_FASTLANE_SCREENSHOTS")?.equals("true", ignoreCase = true) == true ||
      System.getProperty("generateFastlaneScreenshots")?.equals("true", ignoreCase = true) == true

  @Test
  @Config(sdk = [36], qualifiers = "de-rDE-w360dp-h780dp-xxhdpi")
  fun renderGermanStoreScreens() {
    val previousLocale = Locale.getDefault()
    Locale.setDefault(Locale.GERMANY)
    try {
      renderLocaleSet(localeDir = "de-DE", isGerman = true)
    } finally {
      Locale.setDefault(previousLocale)
    }
  }

  @Test
  @Config(sdk = [36], qualifiers = "en-rUS-w360dp-h780dp-xxhdpi")
  fun renderEnglishStoreScreens() {
    val previousLocale = Locale.getDefault()
    Locale.setDefault(Locale.US)
    try {
      renderLocaleSet(localeDir = "en-US", isGerman = false)
    } finally {
      Locale.setDefault(previousLocale)
    }
  }

  private fun renderLocaleSet(localeDir: String, isGerman: Boolean) {
    val now = 1_767_000_000_000L
    val lightVaultState = sampleUiState(now = now, isGerman = isGerman, includeReadyAndReflection = false)
    val darkVaultState = sampleUiState(now = now, isGerman = isGerman, includeReadyAndReflection = true)
    val screenIndex = mutableIntStateOf(1)

    composeRule.setContent {
      when (screenIndex.intValue) {
        1 -> CoolOffTheme(themeStyle = SupporterThemeStyle.GRAPHITE, darkTheme = false) {
          PreviewAppChrome(selectedTab = CoolOffTab.VAULT, showFab = true) {
            VaultScreen(
              uiState = lightVaultState,
              onParkNew = {},
              onItemClick = {},
              onSkipItem = {},
              onBuyItem = {},
              onReflectItem = { _, _ -> },
              onToggleDiscreet = {},
              onOpenSettings = {},
              onDismissSetupBanner = {},
            )
          }
        }
        2 -> CoolOffTheme(themeStyle = SupporterThemeStyle.GRAPHITE, darkTheme = false) {
          PreviewAppChrome(selectedTab = CoolOffTab.ARCHIVE, showFab = false) {
            ArchiveScreen(
              uiState = lightVaultState,
              onSelectFilter = {},
              onSearchQueryChange = {},
              onItemClick = {},
              onOpenSettings = {},
            )
          }
        }
        3 -> CoolOffTheme(themeStyle = SupporterThemeStyle.GRAPHITE, darkTheme = false) {
          PreviewAppChrome(selectedTab = CoolOffTab.SETTINGS, showFab = false) {
            SettingsScreen(
              uiState = lightVaultState,
              onSaveHourlyWage = {},
              onSaveFreeIncomeProfile = { _, _, _, _, _ -> },
              onSaveBudgetProfile = { _, _ -> },
              onSelectDefaultCooldown = {},
              onSelectCurrency = {},
              onSaveGoal = { _, _ -> },
              onSetDiscreetMode = {},
              onSetNotificationsEnabled = {},
              onUnlockSupporter = {},
              onSelectThemeStyle = {},
              buildExportCsv = { "" },
              buildExportJson = { "" },
              onImportBackupJson = {},
              onShowToast = {},
            )
          }
        }
        else -> CoolOffTheme(themeStyle = SupporterThemeStyle.GRAPHITE, darkTheme = true) {
          PreviewAppChrome(selectedTab = CoolOffTab.VAULT, showFab = true) {
            VaultScreen(
              uiState = darkVaultState,
              onParkNew = {},
              onItemClick = {},
              onSkipItem = {},
              onBuyItem = {},
              onReflectItem = { _, _ -> },
              onToggleDiscreet = {},
              onOpenSettings = {},
              onDismissSetupBanner = {},
            )
          }
        }
      }
    }

    for (idx in 1..4) {
      screenIndex.intValue = idx
      composeRule.waitForIdle()
      composeRule.mainClock.advanceTimeBy(800L)
      composeRule.waitForIdle()

      lateinit var bitmap: Bitmap
      composeRule.runOnUiThread {
        val rootView = composeRule.activity.window.decorView
        val width = rootView.width.coerceAtLeast(1)
        val height = rootView.height.coerceAtLeast(1)
        bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        rootView.draw(canvas)
      }
      assertTrue("Rendered screenshot must have non-zero width", bitmap.width > 0)
      assertTrue("Rendered screenshot must have non-zero height", bitmap.height > 0)
      if (shouldWriteScreenshots) {
        val rootDir = resolveRepoRoot()
        val outDir = File(rootDir, "fastlane/metadata/android/$localeDir/images/phoneScreenshots")
        outDir.mkdirs()
        val outFile = File(outDir, "$idx.png")
        FileOutputStream(outFile).use { stream ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
      }
    }
  }

  private fun resolveRepoRoot(): File {
    var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
    while (dir != null) {
      if (File(dir, "fastlane").isDirectory && File(dir, "settings.gradle.kts").isFile) {
        return dir
      }
      dir = dir.parentFile
    }
    return File("..").absoluteFile
  }

  private fun sampleUiState(
    now: Long,
    isGerman: Boolean,
    includeReadyAndReflection: Boolean,
  ): CoolOffUiState {
    val hour = 3_600_000L
    val day = 24L * hour
    val settings = UserSettings(
      hourlyWageCents = 1450L,
      useFreeIncomeMode = true,
      monthlyNetCents = 275_000L,
      monthlyFixedCostsCents = 135_000L,
      weeklyWorkHours = 38.5,
      dailyCommuteMinutes = 50,
      workDaysPerWeek = 5,
      defaultCooldownHours = 72,
      currencySymbol = if (isGerman) "€" else "$",
      savingsGoalName = if (isGerman) "Sommerurlaub" else "Summer Trip",
      savingsGoalCents = 120_000L,
      setupBannerDismissed = true,
      discreetMode = false,
      notificationsEnabled = true,
      isSupporter = true,
      themeStyle = SupporterThemeStyle.GRAPHITE,
    )

    val items = listOf(
      CoolOffItem(
        id = 1L,
        title = if (isGerman) "Sony WH-1000XM5 Kopfhörer" else "Sony WH-1000XM5 Headphones",
        priceCents = 27_900L,
        category = ImpulseCategory.TECH.name,
        mood = ImpulseMood.ANGEBOT.name,
        note = if (isGerman) "Alte Kopfhörer funktionieren eigentlich noch." else "Current headphones still work fine.",
        cooldownHours = 72,
        createdAtMillis = now - if (includeReadyAndReflection) 74 * hour else 49 * hour,
        unlockAtMillis = now + if (includeReadyAndReflection) -2 * hour else 23 * hour,
        status = ItemStatus.COOLING.name,
      ),
      CoolOffItem(
        id = 2L,
        title = if (isGerman) "KI-Pro-Abo (19,99 €/Mt.)" else "AI Pro Plan ($19.99/mo)",
        priceCents = 23_988L,
        category = ImpulseCategory.TECH.name,
        mood = ImpulseMood.NEUGIER.name,
        cooldownHours = 72,
        createdAtMillis = now - 41 * hour,
        unlockAtMillis = now + 31 * hour,
        status = ItemStatus.COOLING.name,
        isSubscription = true,
      ),
      CoolOffItem(
        id = 3L,
        title = if (isGerman) "Espresso-Siebträger Set" else "Espresso Machine Bundle",
        priceCents = 44_900L,
        category = ImpulseCategory.HOME.name,
        mood = ImpulseMood.BELOHNUNG.name,
        cooldownHours = 72,
        createdAtMillis = now - 29 * hour,
        unlockAtMillis = now + 43 * hour,
        status = ItemStatus.COOLING.name,
      ),
      CoolOffItem(
        id = 4L,
        title = if (isGerman) "Mechanische RGB-Tastatur" else "Mechanical RGB Keyboard",
        priceCents = 16_900L,
        category = ImpulseCategory.TECH.name,
        mood = ImpulseMood.ANGEBOT.name,
        cooldownHours = 72,
        createdAtMillis = now - 14 * day,
        unlockAtMillis = now - 11 * day,
        status = ItemStatus.SKIPPED.name,
        decidedAtMillis = now - 11 * day,
        reflectionAnswer = ReflectionAnswer.NO.name,
        reflectedAtMillis = now - 3 * day,
      ),
      CoolOffItem(
        id = 5L,
        title = if (isGerman) "Limitierte Sneaker Drop" else "Limited Sneaker Drop",
        priceCents = 21_500L,
        category = ImpulseCategory.MODE.name,
        mood = ImpulseMood.STRESS.name,
        cooldownHours = 72,
        createdAtMillis = now - 12 * day,
        unlockAtMillis = now - 9 * day,
        status = ItemStatus.SKIPPED.name,
        decidedAtMillis = now - 9 * day,
        reflectionAnswer = ReflectionAnswer.NO.name,
        reflectedAtMillis = now - 2 * day,
      ),
      CoolOffItem(
        id = 6L,
        title = if (isGerman) "Streaming-Paket Plus" else "Streaming Bundle Plus",
        priceCents = 17_988L,
        category = ImpulseCategory.HOBBY.name,
        mood = ImpulseMood.ANGEBOT.name,
        cooldownHours = 72,
        createdAtMillis = now - 10 * day,
        unlockAtMillis = now - 7 * day,
        status = ItemStatus.SKIPPED.name,
        decidedAtMillis = now - 7 * day,
        reflectionAnswer = ReflectionAnswer.NO.name,
        reflectedAtMillis = now - 1 * day,
        isSubscription = true,
      ),
      CoolOffItem(
        id = 7L,
        title = if (isGerman) "Smartwatch Armband-Set" else "Smartwatch Strap Pack",
        priceCents = 8_900L,
        category = ImpulseCategory.MODE.name,
        mood = ImpulseMood.BELOHNUNG.name,
        cooldownHours = 48,
        createdAtMillis = now - 8 * day,
        unlockAtMillis = now - 6 * day,
        status = ItemStatus.SKIPPED.name,
        decidedAtMillis = now - 6 * day,
        reflectionAnswer = ReflectionAnswer.NO.name,
        reflectedAtMillis = now - 1 * day,
      ),
      CoolOffItem(
        id = 8L,
        title = if (isGerman) "Laufschuhe (Ersatz)" else "Running Shoes (Replacement)",
        priceCents = 11_900L,
        category = ImpulseCategory.HOBBY.name,
        mood = ImpulseMood.BEDUERFNIS.name,
        cooldownHours = 72,
        createdAtMillis = now - 20 * day,
        unlockAtMillis = now - 17 * day,
        status = ItemStatus.BOUGHT.name,
        decidedAtMillis = now - 17 * day,
        reflectionAnswer = ReflectionAnswer.YES.name,
        reflectedAtMillis = now - 9 * day,
      ),
    )

    return CoolOffUiState(
      items = items,
      settings = settings,
      nowMillis = now,
      isLoaded = true,
    )
  }

  @Composable
  private fun PreviewAppChrome(
    selectedTab: CoolOffTab,
    showFab: Boolean,
    content: @Composable () -> Unit,
  ) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      floatingActionButton = {
        if (showFab) {
          ExtendedFloatingActionButton(
            onClick = {},
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(stringResource(R.string.fab_chill)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          )
        }
      },
      bottomBar = {
        Column {
          HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
          ) {
            CoolOffTab.entries.forEach { tab ->
              val selected = selectedTab == tab
              val tabLabel = stringResource(tab.labelRes)
              NavigationBarItem(
                selected = selected,
                onClick = {},
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tabLabel,
                  )
                },
                label = { Text(tabLabel) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        content()
      }
    }
  }
}
