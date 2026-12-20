package com.example.qround

import android.content.ContentResolver
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qround.ui.QrOrganizerViewModel
import com.example.qround.ui.screens.AddEditQrSheet
import com.example.qround.ui.screens.QrDetailSheet
import com.example.qround.ui.screens.QrHomeScreen
import com.example.qround.ui.components.UpdateDialog
import com.example.qround.ui.screens.QrScannerModal
import com.example.qround.ui.screens.QrSelectionSheet
import com.example.qround.ui.theme.QRoundTheme

class MainActivity : ComponentActivity() {

    private val viewModel: QrOrganizerViewModel by viewModels {
        QrOrganizerViewModel.Factory
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            )
        )

        if (savedInstanceState == null) {
            extractSharedImageUri(intent)?.let { sharedUri ->
                viewModel.handleUploadedImageUri(sharedUri)
            }
        }

        setContent {
            QRoundTheme {
                QRoundApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedImageUri(intent)?.let { sharedUri ->
            viewModel.handleUploadedImageUri(sharedUri)
        }
    }

    private fun extractSharedImageUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val mimeType = intent.type ?: return null
        if (!mimeType.startsWith("image/")) return null

        val uri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            ?: return null
        val scheme = uri.scheme?.lowercase()
        return if (
            scheme == ContentResolver.SCHEME_CONTENT ||
            scheme == ContentResolver.SCHEME_ANDROID_RESOURCE
        ) {
            uri
        } else {
            null
        }
    }
}

@Composable
private fun QRoundApp(viewModel: QrOrganizerViewModel) {
    val homeUiState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val updateInfo by viewModel.updateInfo.collectAsStateWithLifecycle()
    val otaDownloadState by viewModel.otaDownloadState.collectAsStateWithLifecycle()
    val activeDetailId by viewModel.activeDetailId.collectAsStateWithLifecycle()
    val isScannerOpen by viewModel.isScannerOpen.collectAsStateWithLifecycle()
    val isExtractingUpload by viewModel.isExtractingUpload.collectAsStateWithLifecycle()
    val multiQrState by viewModel.multiQrState.collectAsStateWithLifecycle()
    val isAddEditSheetOpen by viewModel.isAddEditSheetOpen.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val detailItem by viewModel.detailItem.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    QrHomeScreen(
        uiState = homeUiState,
        isExtractingUpload = isExtractingUpload,
        snackbarHostState = snackbarHostState,
        onFilterSelected = viewModel::onFilterSelected,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onOpenScanner = viewModel::openScanner,
        onUploadImageSelected = viewModel::handleUploadedImageUri,
        onQrClick = { item -> viewModel.openDetail(item.id) },
        onEditQr = { item -> viewModel.startEditQr(item, fromDetail = false) },
        onTogglePin = viewModel::togglePin,
        onDeleteQr = viewModel::deleteQrCode,
        loadBitmap = viewModel::loadSavedBitmap,
        getShareUri = viewModel::getShareUri,
        saveQrImage = viewModel::saveQrToGallery,
        onCheckForUpdates = { viewModel.checkForUpdates(isManualCheck = true) }
    )

    if (isScannerOpen) {
        QrScannerModal(
            onDismiss = viewModel::closeScanner,
            onQrDetected = viewModel::onCameraQrDetected
        )
    }

    val multiState = multiQrState
    if (multiState != null && multiState.candidates.isNotEmpty()) {
        QrSelectionSheet(
            candidates = multiState.candidates,
            onSelect = viewModel::onMultiQrSelected,
            onDismiss = viewModel::dismissMultiQrSelection
        )
    }

    if (activeDetailId != null) {
        QrDetailSheet(
            item = detailItem,
            snackbarHostState = snackbarHostState,
            onDismiss = viewModel::closeDetail,
            onEdit = { item -> viewModel.startEditQr(item, fromDetail = true) },
            onTogglePin = viewModel::togglePin,
            onDelete = viewModel::deleteQrCode,
            loadBitmap = viewModel::loadSavedBitmap,
            getShareUri = viewModel::getShareUri,
            saveQrImage = viewModel::saveQrToGallery
        )
    }

    if (isAddEditSheetOpen) {
        AddEditQrSheet(
            formState = formState,
            onDismiss = viewModel::closeAddEditSheet,
            onImagePicked = viewModel::onImagePickedInForm,
            onTitleChanged = viewModel::onTitleChanged,
            onOwnerTypeChanged = viewModel::onOwnerTypeChanged,
            onOwnerNameChanged = viewModel::onOwnerNameChanged,
            onNotesChanged = viewModel::onNotesChanged,
            onPinnedChanged = viewModel::onPinnedChanged,
            onViewDuplicate = viewModel::onViewDuplicateQr,
            onSave = viewModel::saveForm
        )
    }

    val currentUpdateInfo = updateInfo
    if (currentUpdateInfo != null) {
        UpdateDialog(
            versionInfo = currentUpdateInfo,
            downloadState = otaDownloadState,
            onStartDownload = { viewModel.startOtaDownload(currentUpdateInfo) },
            onInstallApk = { apkFile -> viewModel.installDownloadedApk(context, apkFile) },
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}
