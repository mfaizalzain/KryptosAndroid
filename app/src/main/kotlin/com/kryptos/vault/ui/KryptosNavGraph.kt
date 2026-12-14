package com.kryptos.vault.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kryptos.vault.KryptosApp
import com.kryptos.vault.data.Template
import com.kryptos.vault.ui.detail.EntryDetailScreen
import com.kryptos.vault.ui.edit.EntryEditScreen
import com.kryptos.vault.ui.edit.ScanResultKeys
import com.kryptos.vault.ui.list.VaultListScreen
import com.kryptos.vault.ui.lock.LockScreen
import com.kryptos.vault.ui.nfc.NfcCardScanScreen
import com.kryptos.vault.ui.nfc.NfcPassportScanScreen
import com.kryptos.vault.ui.scan.QrScanScreen
import com.kryptos.vault.ui.scan.ScanScreen

private object Routes {
    const val LOCK = "lock"
    const val LIST = "list"
    const val DETAIL = "detail/{id}"
    const val EDIT = "edit/{id}"
    const val SCAN = "scan/{template}"
    const val QR_SCAN = "qr_scan"
    const val NFC = "nfc/{template}"
    const val CARD_NFC = "card_nfc"
    fun detail(id: Long) = "detail/$id"
    fun edit(id: Long) = "edit/$id"
    fun scan(template: Template) = "scan/${template.name}"
    fun nfc(template: Template) = "nfc/${template.name}"
}

private const val TRANSITION_MS = 280

@Composable
fun KryptosNavGraph(unlocked: MutableState<Boolean>) {
    val nav = rememberNavController()
    val app = LocalContext.current.applicationContext as KryptosApp
    val account by app.authManager.accountFlow.collectAsState()

    val vm: VaultViewModel = viewModel(
        key = account?.id,
        factory = VaultViewModel.Factory,
    )

    NavHost(
        navController = nav,
        startDestination = if (unlocked.value) Routes.LIST else Routes.LOCK,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(TRANSITION_MS, easing = FastOutSlowInEasing),
                initialOffset = { it / 5 },
            ) + fadeIn(animationSpec = tween(TRANSITION_MS))
        },
        exitTransition = {
            fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(220))
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(TRANSITION_MS, easing = FastOutSlowInEasing),
                targetOffset = { it / 5 },
            ) + fadeOut(animationSpec = tween(200))
        },
    ) {
        composable(
            Routes.LOCK,
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(240)) },
        ) {
            LockScreen(onUnlocked = {
                unlocked.value = true
                nav.navigate(Routes.LIST) {
                    popUpTo(Routes.LOCK) { inclusive = true }
                }
            })
        }
        composable(Routes.LIST) { entry ->
            val quickQrData = entry.savedStateHandle.get<String>(ScanResultKeys.RAW_TEXT)
            if (quickQrData != null) {
                entry.savedStateHandle.remove<String>(ScanResultKeys.RAW_TEXT)
                nav.navigate(Routes.edit(0))
                nav.currentBackStackEntry?.savedStateHandle?.set(ScanResultKeys.RAW_TEXT, quickQrData)
                nav.currentBackStackEntry?.savedStateHandle?.set(ScanResultKeys.PREFILL_TEMPLATE, Template.QR_CODE.name)
            }

            VaultListScreen(
                viewModel = vm,
                onOpen = { nav.navigate(Routes.detail(it)) },
                onAdd = { nav.navigate(Routes.edit(0)) },
                onQrScan = { nav.navigate(Routes.QR_SCAN) },
                onSignOut = {
                    unlocked.value = false
                    nav.navigate(Routes.LOCK) {
                        popUpTo(Routes.LIST) { inclusive = true }
                    }
                },
            )
        }
        composable(
            Routes.DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: return@composable
            EntryDetailScreen(
                id = id,
                viewModel = vm,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate(Routes.edit(id)) },
            )
        }
        composable(
            Routes.EDIT,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            EntryEditScreen(
                id = id,
                viewModel = vm,
                savedStateHandle = entry.savedStateHandle,
                onDone = { nav.popBackStack() },
                onScan = { template -> nav.navigate(Routes.scan(template)) },
                onQrScan = { nav.navigate(Routes.QR_SCAN) },
                onNfcScan = { template, prefillJson ->
                    if (template == Template.PAYMENT_CARD) {
                        nav.navigate(Routes.CARD_NFC)
                    } else {
                        nav.navigate(Routes.nfc(template))
                        nav.currentBackStackEntry?.savedStateHandle
                            ?.set(ScanResultKeys.NFC_PREFILL_FIELDS_JSON, prefillJson)
                    }
                },
            )
        }
        composable(
            Routes.SCAN,
            arguments = listOf(navArgument("template") { type = NavType.StringType }),
        ) { entry ->
            val template = entry.arguments?.getString("template")
                ?.let { runCatching { Template.valueOf(it) }.getOrNull() }
                ?: return@composable
            ScanScreen(
                template = template,
                onCancel = { nav.popBackStack() },
                onApply = { parsedJson, rawText, attachment ->
                    val prev = nav.previousBackStackEntry?.savedStateHandle
                    prev?.set(ScanResultKeys.PARSED_FIELDS_JSON, parsedJson)
                    prev?.set(ScanResultKeys.RAW_TEXT, rawText)
                    prev?.set(ScanResultKeys.ATTACHMENT, attachment)
                    nav.popBackStack()
                },
            )
        }
        composable(Routes.QR_SCAN) {
            QrScanScreen(
                onCancel = { nav.popBackStack() },
                onResult = { value ->
                    val prev = nav.previousBackStackEntry?.savedStateHandle
                    prev?.set(ScanResultKeys.RAW_TEXT, value)
                    nav.popBackStack()
                },
            )
        }
        composable(
            Routes.NFC,
            arguments = listOf(navArgument("template") { type = NavType.StringType }),
        ) { entry ->
            val prefill: String? = entry.savedStateHandle[ScanResultKeys.NFC_PREFILL_FIELDS_JSON]
            NfcPassportScanScreen(
                prefillFieldsJson = prefill,
                onCancel = { nav.popBackStack() },
                onApply = { parsedJson, attachment ->
                    val prev = nav.previousBackStackEntry?.savedStateHandle
                    prev?.set(ScanResultKeys.PARSED_FIELDS_JSON, parsedJson)
                    prev?.set(ScanResultKeys.RAW_TEXT, "")
                    if (attachment != null) prev?.set(ScanResultKeys.ATTACHMENT, attachment)
                    nav.popBackStack()
                },
            )
        }
        composable(Routes.CARD_NFC) {
            NfcCardScanScreen(
                onCancel = { nav.popBackStack() },
                onApply = { parsedJson ->
                    val prev = nav.previousBackStackEntry?.savedStateHandle
                    prev?.set(ScanResultKeys.PARSED_FIELDS_JSON, parsedJson)
                    nav.popBackStack()
                },
            )
        }
    }
}
