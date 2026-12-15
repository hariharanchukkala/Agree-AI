package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.AgreeAiViewModel
import com.example.ui.screens.AgreementDetailScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ScanScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.MyApplicationTheme

private enum class TopLevelRoute(
  val route: String,
  val label: String,
  val icon: ImageVector,
) {
  HOME("home", "Home", Icons.Rounded.Home),
  CREATE("create", "Create", Icons.Rounded.AddCircleOutline),
  SCAN("scan", "Scan", Icons.Rounded.DocumentScanner),
  VAULT("vault", "Vault", Icons.Rounded.FolderCopy),
}

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        AgreeAiAppRoot()
      }
    }
  }
}

@Composable
private fun AgreeAiAppRoot(vm: AgreeAiViewModel = viewModel()) {
  val navController = rememberNavController()
  val backStack by navController.currentBackStackEntryAsState()
  val currentRoute = backStack?.destination?.route

  val agreements by vm.agreements.collectAsStateWithLifecycle()
  val userPrefs by vm.userPrefs.collectAsStateWithLifecycle()
  val createState by vm.createState.collectAsStateWithLifecycle()
  val scanState by vm.scanState.collectAsStateWithLifecycle()
  val reviewState by vm.reviewState.collectAsStateWithLifecycle()

  var createInitialMode by remember { mutableIntStateOf(0) }

  val showBottomBar = TopLevelRoute.entries.any { it.route == currentRoute }

  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    bottomBar = {
      if (showBottomBar) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
          TopLevelRoute.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
              selected = selected,
              onClick = {
                if (dest == TopLevelRoute.CREATE) createInitialMode = 0
                navController.navigate(dest.route) {
                  popUpTo(TopLevelRoute.HOME.route) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              icon = { Icon(dest.icon, contentDescription = dest.label) },
              label = { Text(dest.label, maxLines = 1) },
            )
          }
        }
      }
    },
  ) { innerPadding ->
    NavHost(
      navController = navController,
      startDestination = TopLevelRoute.HOME.route,
      modifier = Modifier.padding(innerPadding),
    ) {
      composable(TopLevelRoute.HOME.route) {
        HomeScreen(
          agreements = agreements,
          preferredLanguage = userPrefs.preferredLanguage,
          onSelectPreferredLanguage = vm::setPreferredLanguage,
          onOpenTemplate = { category ->
            vm.selectTemplateCategory(category)
            createInitialMode = 0
            navController.navigate(TopLevelRoute.CREATE.route) {
              popUpTo(TopLevelRoute.HOME.route) { saveState = true }
              launchSingleTop = true
            }
          },
          onOpenVoiceCreate = {
            createInitialMode = 1
            navController.navigate(TopLevelRoute.CREATE.route) {
              popUpTo(TopLevelRoute.HOME.route) { saveState = true }
              launchSingleTop = true
            }
          },
          onOpenScanner = {
            navController.navigate(TopLevelRoute.SCAN.route) {
              popUpTo(TopLevelRoute.HOME.route) { saveState = true }
              launchSingleTop = true
            }
          },
          onOpenAgreement = { id ->
            navController.navigate("detail/$id")
          },
          onOpenVault = {
            navController.navigate(TopLevelRoute.VAULT.route) {
              popUpTo(TopLevelRoute.HOME.route) { saveState = true }
              launchSingleTop = true
            }
          },
        )
      }

      composable(TopLevelRoute.CREATE.route) {
        CreateScreen(
          uiState = createState,
          preferredLanguage = userPrefs.preferredLanguage,
          initialMode = createInitialMode,
          onSelectCategory = vm::selectTemplateCategory,
          onCreateFromTemplate = { category, values ->
            vm.createFromTemplate(category, values) { createdId ->
              navController.navigate("detail/$createdId")
            }
          },
          onDraftWithAi = { prompt, category, explainLang ->
            vm.draftWithVoiceOrPrompt(prompt, category, explainLang) { createdId ->
              navController.navigate("detail/$createdId")
            }
          },
          onClearError = vm::clearCreateError,
        )
      }

      composable(TopLevelRoute.SCAN.route) {
        ScanScreen(
          uiState = scanState,
          preferredLanguage = userPrefs.preferredLanguage,
          onBitmapCaptured = vm::processScannedBitmapLocally,
          onTextEdited = vm::updateScannedTextAndReanalyze,
          onLoadSampleScan = vm::loadSamplePaperAgreementForTesting,
          onSaveLocalScan = {
            vm.saveLocalScanOffline { savedId ->
              navController.navigate("detail/$savedId")
            }
          },
          onRunAiDeepScan = { targetLang ->
            vm.runAiDeepScan(targetLang) { savedId ->
              navController.navigate("detail/$savedId")
            }
          },
          onClearError = vm::clearScanError,
        )
      }

      composable(TopLevelRoute.VAULT.route) {
        VaultScreen(
          agreements = agreements,
          onOpenAgreement = { id -> navController.navigate("detail/$id") },
        )
      }

      composable(
        route = "detail/{agreementId}",
        arguments = listOf(navArgument("agreementId") { type = NavType.StringType }),
      ) { entry ->
        val agreementId = entry.arguments?.getString("agreementId") ?: ""
        val agreement by vm.observeAgreement(agreementId).collectAsStateWithLifecycle(initialValue = null)
        AgreementDetailScreen(
          agreement = agreement,
          userPrefs = userPrefs,
          reviewState = reviewState,
          ttsHelper = vm.ttsHelper,
          onBack = { navController.popBackStack() },
          onRunAiRiskAudit = vm::runAiRiskAudit,
          onTranslateAndExplain = vm::translateAndExplain,
          onApplyFix = vm::applySuggestedClauseFix,
          onCompleteSigning = { ctx, id, name, aadhaar, bioVerified, method ->
            vm.completeAadhaarBiometricSigning(ctx, id, name, aadhaar, bioVerified, method) {}
          },
          onDeleteDraft = { id ->
            vm.deleteAgreement(id) {
              navController.popBackStack()
            }
          },
          onClearMessages = vm::clearReviewMessages,
        )
      }
    }
  }
}
