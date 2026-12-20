package com.example.qround.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.LruCache
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.qround.QRoundApplication
import com.example.qround.data.AppVersionInfo
import com.example.qround.data.ExtractedQr
import com.example.qround.data.OtaDownloadState
import com.example.qround.data.OtaUpdateManager
import com.example.qround.data.OwnerType
import com.example.qround.data.QrCodeEntity
import com.example.qround.data.QrRepository
import com.example.qround.data.VersionRepository
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OwnerFilter {
    ALL,
    MINE,
    OTHERS
}

data class QrHomeUiState(
    val items: List<QrCodeEntity> = emptyList(),
    val allCount: Int = 0,
    val mineCount: Int = 0,
    val othersCount: Int = 0,
    val selectedFilter: OwnerFilter = OwnerFilter.ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = true
)

data class MultiQrCandidateState(
    val candidates: List<ExtractedQr> = emptyList(),
    val replaceExistingForm: Boolean = false
)

data class AddEditFormState(
    val editingId: Long? = null,
    val returnToDetailId: Long? = null,
    val title: String = "",
    val ownerType: OwnerType = OwnerType.MINE,
    val ownerName: String = "",
    val notes: String = "",
    val isPinned: Boolean = false,
    val extractedQr: ExtractedQr? = null,
    val existingFileName: String? = null,
    val previewBitmap: Bitmap? = null,
    val decodedContent: String? = null,
    val duplicateMatch: QrCodeEntity? = null,
    val isInspectingImage: Boolean = false,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val titleError: String? = null,
    val ownerNameError: String? = null,
    val imageError: String? = null
)

class QrOrganizerViewModel(
    application: Application,
    private val repository: QrRepository
) : AndroidViewModel(application) {

    private val _updateInfo = MutableStateFlow<AppVersionInfo?>(null)
    val updateInfo: StateFlow<AppVersionInfo?> = _updateInfo.asStateFlow()

    val otaDownloadState: StateFlow<OtaDownloadState> = OtaUpdateManager.downloadState

    private val selectedFilter = MutableStateFlow(OwnerFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private var latestAllItems: List<QrCodeEntity> = emptyList()

    init {
        checkForUpdates()
    }

    fun checkForUpdates(isManualCheck: Boolean = false) {
        viewModelScope.launch {
            val remoteVersion = VersionRepository.fetchLatestVersion()
            if (remoteVersion == null) {
                if (isManualCheck) {
                    _events.tryEmit("Unable to connect to update server.")
                }
                return@launch
            }
            val localVersionCode = try {
                val app = getApplication<Application>()
                val pInfo = app.packageManager.getPackageInfo(app.packageName, 0)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                    pInfo.longVersionCode.toInt()
                } else {
                    @Suppress("DEPRECATION")
                    pInfo.versionCode
                }
            } catch (e: Exception) {
                1
            }

            if (remoteVersion.versionCode > localVersionCode) {
                _updateInfo.value = remoteVersion
                if (isManualCheck) {
                    _events.tryEmit("New update available (v${remoteVersion.versionName})")
                }
            } else {
                if (isManualCheck) {
                    _events.tryEmit("QRound is up to date (v${remoteVersion.versionName})")
                }
            }
        }
    }

    fun startOtaDownload(info: AppVersionInfo) {
        val apkUrl = info.apkUrl ?: return
        viewModelScope.launch {
            OtaUpdateManager.downloadApk(getApplication(), apkUrl, info.versionCode)
        }
    }

    fun installDownloadedApk(context: Context, apkFile: File) {
        if (!OtaUpdateManager.canInstallPackages(context)) {
            OtaUpdateManager.openInstallUnknownAppsSettings(context)
        } else {
            OtaUpdateManager.installApk(context, apkFile)
        }
    }

    fun dismissUpdateDialog() {
        _updateInfo.value = null
        OtaUpdateManager.resetState()
    }

    private val _activeDetailId = MutableStateFlow<Long?>(null)
    val activeDetailId: StateFlow<Long?> = _activeDetailId.asStateFlow()

    private val _isScannerOpen = MutableStateFlow(false)
    val isScannerOpen: StateFlow<Boolean> = _isScannerOpen.asStateFlow()

    private val _isExtractingUpload = MutableStateFlow(false)
    val isExtractingUpload: StateFlow<Boolean> = _isExtractingUpload.asStateFlow()

    private val _multiQrState = MutableStateFlow<MultiQrCandidateState?>(null)
    val multiQrState: StateFlow<MultiQrCandidateState?> = _multiQrState.asStateFlow()

    private val _isAddEditSheetOpen = MutableStateFlow(false)
    val isAddEditSheetOpen: StateFlow<Boolean> = _isAddEditSheetOpen.asStateFlow()

    private val _formState = MutableStateFlow(AddEditFormState())
    val formState: StateFlow<AddEditFormState> = _formState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val bitmapCache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    val homeUiState: StateFlow<QrHomeUiState> = combine(
        repository.observeAll(),
        selectedFilter,
        searchQuery
    ) { allItems, filter, query ->
        latestAllItems = allItems
        refreshDuplicateMatchIfNeeded(allItems)
        val filtered = filterQrCodes(
            items = allItems,
            filter = filter,
            query = query
        )

        QrHomeUiState(
            items = filtered,
            allCount = allItems.size,
            mineCount = allItems.count { it.ownerType == OwnerType.MINE },
            othersCount = allItems.count { it.ownerType == OwnerType.OTHERS },
            selectedFilter = filter,
            searchQuery = query,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QrHomeUiState()
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val detailItem: StateFlow<QrCodeEntity?> = _activeDetailId
        .flatMapLatest { id ->
            if (id != null) {
                repository.observeById(id)
            } else {
                flowOf(null)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun onFilterSelected(filter: OwnerFilter) {
        selectedFilter.value = filter
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun openDetail(qrId: Long) {
        _activeDetailId.value = qrId
    }

    fun closeDetail() {
        _activeDetailId.value = null
    }

    fun openScanner() {
        _activeDetailId.value = null
        _isScannerOpen.value = true
    }

    fun closeScanner() {
        _isScannerOpen.value = false
    }

    fun onCameraQrDetected(extractedQr: ExtractedQr) {
        _isScannerOpen.value = false
        openAddFormWithExtractedQr(extractedQr)
    }

    fun handleUploadedImageUri(uri: Uri) {
        if (_isExtractingUpload.value) return
        _activeDetailId.value = null
        _isExtractingUpload.value = true

        viewModelScope.launch {
            repository.extractQrsFromUri(uri)
                .onSuccess { extractedList ->
                    _isExtractingUpload.value = false
                    when {
                        extractedList.size == 1 -> {
                            openAddFormWithExtractedQr(extractedList.first())
                        }
                        extractedList.size > 1 -> {
                            _multiQrState.value = MultiQrCandidateState(
                                candidates = extractedList,
                                replaceExistingForm = false
                            )
                        }
                        else -> {
                            _events.tryEmit("No valid QR code found in that image.")
                        }
                    }
                }
                .onFailure { error ->
                    _isExtractingUpload.value = false
                    _events.tryEmit(
                        error.localizedMessage
                            ?: "No valid QR code detected. Please try another image."
                    )
                }
        }
    }

    fun onMultiQrSelected(selected: ExtractedQr) {
        val currentMulti = _multiQrState.value ?: return
        currentMulti.candidates.forEach { candidate ->
            if (candidate !== selected && !candidate.bitmap.isRecycled) {
                candidate.bitmap.recycle()
            }
        }
        _multiQrState.value = null

        if (currentMulti.replaceExistingForm) {
            applyExtractedQrToExistingForm(selected)
        } else {
            openAddFormWithExtractedQr(selected)
        }
    }

    fun dismissMultiQrSelection() {
        val currentMulti = _multiQrState.value
        currentMulti?.candidates?.forEach { candidate ->
            if (!candidate.bitmap.isRecycled) {
                candidate.bitmap.recycle()
            }
        }
        _multiQrState.value = null
    }

    private fun openAddFormWithExtractedQr(extractedQr: ExtractedQr) {
        recycleUnsavedFormBitmap()
        val duplicate = findDuplicateQr(
            decodedContent = extractedQr.decodedContent,
            editingId = null,
            existingItems = latestAllItems
        )
        _formState.value = AddEditFormState(
            extractedQr = extractedQr,
            previewBitmap = extractedQr.bitmap,
            decodedContent = extractedQr.decodedContent,
            duplicateMatch = duplicate
        )
        _isAddEditSheetOpen.value = true
    }

    fun startEditQr(item: QrCodeEntity, fromDetail: Boolean = false) {
        recycleUnsavedFormBitmap()
        _activeDetailId.value = null
        _formState.value = AddEditFormState(
            editingId = item.id,
            returnToDetailId = if (fromDetail) item.id else null,
            title = item.title,
            ownerType = item.ownerType,
            ownerName = item.ownerName.orEmpty(),
            notes = item.notes.orEmpty(),
            isPinned = item.isPinned,
            existingFileName = item.imageFileName,
            decodedContent = item.decodedContent
        )
        _isAddEditSheetOpen.value = true
        viewModelScope.launch {
            val bitmap = loadSavedBitmap(item.imageFileName)
            _formState.update { current ->
                if ((current.editingId == item.id) && (current.extractedQr == null)) {
                    current.copy(previewBitmap = bitmap)
                } else {
                    current
                }
            }
        }
    }

    fun closeAddEditSheet() {
        val returnDetailId = _formState.value.returnToDetailId
        recycleUnsavedFormBitmap()
        _isAddEditSheetOpen.value = false
        _formState.value = AddEditFormState()
        if (returnDetailId != null) {
            _activeDetailId.value = returnDetailId
        }
    }

    fun onImagePickedInForm(uri: Uri) {
        _formState.update {
            it.copy(
                isInspectingImage = true,
                imageError = null
            )
        }
        viewModelScope.launch {
            repository.extractQrsFromUri(uri)
                .onSuccess { extractedList ->
                    when {
                        extractedList.size == 1 -> {
                            applyExtractedQrToExistingForm(extractedList.first())
                        }
                        extractedList.size > 1 -> {
                            _formState.update { it.copy(isInspectingImage = false) }
                            _multiQrState.value = MultiQrCandidateState(
                                candidates = extractedList,
                                replaceExistingForm = true
                            )
                        }
                        else -> {
                            _formState.update {
                                it.copy(
                                    isInspectingImage = false,
                                    imageError = "No valid QR code detected in that image."
                                )
                            }
                        }
                    }
                }
                .onFailure { error ->
                    _formState.update {
                        it.copy(
                            isInspectingImage = false,
                            imageError = error.localizedMessage
                                ?: "No valid QR code detected. Please try another image."
                        )
                    }
                }
        }
    }

    private fun applyExtractedQrToExistingForm(extracted: ExtractedQr) {
        recycleUnsavedFormBitmap()
        _formState.update { state ->
            val duplicate = findDuplicateQr(
                decodedContent = extracted.decodedContent,
                editingId = state.editingId,
                existingItems = latestAllItems
            )
            state.copy(
                extractedQr = extracted,
                previewBitmap = extracted.bitmap,
                decodedContent = extracted.decodedContent,
                duplicateMatch = duplicate,
                isInspectingImage = false,
                imageError = null
            )
        }
    }

    fun onViewDuplicateQr(existing: QrCodeEntity) {
        recycleUnsavedFormBitmap()
        _isAddEditSheetOpen.value = false
        _formState.value = AddEditFormState()
        _activeDetailId.value = existing.id
    }

    fun onTitleChanged(value: String) {
        _formState.update {
            it.copy(title = value, titleError = null)
        }
    }

    fun onOwnerTypeChanged(ownerType: OwnerType) {
        _formState.update {
            it.copy(ownerType = ownerType, ownerNameError = null)
        }
    }

    fun onOwnerNameChanged(value: String) {
        _formState.update {
            it.copy(ownerName = value, ownerNameError = null)
        }
    }

    fun onNotesChanged(value: String) {
        _formState.update {
            it.copy(notes = value)
        }
    }

    fun onPinnedChanged(isPinned: Boolean) {
        _formState.update {
            it.copy(isPinned = isPinned)
        }
    }

    fun saveForm() {
        val snapshot = _formState.value
        if (snapshot.isSaving || snapshot.saveSuccess || snapshot.isInspectingImage) return

        val trimmedTitle = snapshot.title.trim()
        val trimmedOwnerName = snapshot.ownerName.trim()
        val hasTitle = trimmedTitle.isNotEmpty()
        val requiresOwnerName = snapshot.ownerType == OwnerType.OTHERS
        val hasOwnerName = !requiresOwnerName || trimmedOwnerName.isNotEmpty()
        val hasValidQr = snapshot.extractedQr != null ||
            (snapshot.editingId != null && snapshot.existingFileName != null)

        if (!hasTitle || !hasOwnerName || !hasValidQr) {
            _formState.update {
                it.copy(
                    titleError = if (!hasTitle) "Please enter a QR name" else null,
                    ownerNameError = if (!hasOwnerName) "Please enter owner's name" else null,
                    imageError = if (!hasValidQr) "Please scan or upload a valid QR code" else null
                )
            }
            return
        }

        _formState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val editingId = snapshot.editingId
            val result: Result<Unit> = if (editingId == null) {
                repository.addExtractedQrCode(
                    title = trimmedTitle,
                    ownerType = snapshot.ownerType,
                    ownerName = trimmedOwnerName,
                    notes = snapshot.notes,
                    isPinned = snapshot.isPinned,
                    extractedQr = requireNotNull(snapshot.extractedQr)
                ).map { }
            } else {
                repository.updateQrCode(
                    id = editingId,
                    title = trimmedTitle,
                    ownerType = snapshot.ownerType,
                    ownerName = trimmedOwnerName,
                    notes = snapshot.notes,
                    isPinned = snapshot.isPinned,
                    newExtractedQr = snapshot.extractedQr
                )
            }

            result
                .onSuccess {
                    _formState.update { it.copy(isSaving = false, saveSuccess = true) }
                    delay(260)
                    val returnDetailId = snapshot.returnToDetailId
                    recycleUnsavedFormBitmap()
                    _isAddEditSheetOpen.value = false
                    _formState.value = AddEditFormState()
                    if (returnDetailId != null) {
                        _activeDetailId.value = returnDetailId
                    }
                    _events.tryEmit(
                        if (editingId == null) "QR code saved" else "QR code updated"
                    )
                }
                .onFailure { error ->
                    _formState.update { it.copy(isSaving = false, saveSuccess = false) }
                    _events.tryEmit(error.localizedMessage ?: "Failed to save QR code")
                }
        }
    }

    fun togglePin(item: QrCodeEntity) {
        viewModelScope.launch {
            repository.togglePin(item.id, item.isPinned)
        }
    }

    fun deleteQrCode(item: QrCodeEntity) {
        viewModelScope.launch {
            repository.deleteQrCode(item)
            bitmapCache.remove(item.imageFileName)
            if (_activeDetailId.value == item.id) {
                _activeDetailId.value = null
            }
            _events.tryEmit("Deleted \"${item.title}\"")
        }
    }

    suspend fun loadSavedBitmap(fileName: String): Bitmap? {
        bitmapCache[fileName]?.let { cached ->
            if (!cached.isRecycled) return cached
            bitmapCache.remove(fileName)
        }
        return repository.loadSavedBitmap(fileName)?.also { loaded ->
            bitmapCache.put(fileName, loaded)
        }
    }

    fun getShareUri(fileName: String): Uri? = repository.getShareUri(fileName)

    private fun refreshDuplicateMatchIfNeeded(allItems: List<QrCodeEntity>) {
        if (!_isAddEditSheetOpen.value) return
        _formState.update { state ->
            val match = findDuplicateQr(
                decodedContent = state.decodedContent,
                editingId = state.editingId,
                existingItems = allItems
            )
            if (match == state.duplicateMatch) state else state.copy(duplicateMatch = match)
        }
    }

    fun saveQrToGallery(item: QrCodeEntity, onResult: (Result<Uri>) -> Unit) {
        viewModelScope.launch {
            val result = repository.saveBitmapToGallery(item.imageFileName, item.title)
            onResult(result)
        }
    }

    private fun recycleUnsavedFormBitmap() {
        val extracted = _formState.value.extractedQr ?: return
        if (!extracted.bitmap.isRecycled) {
            extracted.bitmap.recycle()
        }
    }

    override fun onCleared() {
        super.onCleared()
        recycleUnsavedFormBitmap()
        dismissMultiQrSelection()
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as QRoundApplication
                QrOrganizerViewModel(app, app.repository)
            }
        }
    }
}

internal fun findDuplicateQr(
    decodedContent: String?,
    editingId: Long?,
    existingItems: List<QrCodeEntity>
): QrCodeEntity? {
    val normalized = decodedContent?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return existingItems.firstOrNull { item ->
        item.id != editingId && item.decodedContent?.trim() == normalized
    }
}

internal fun filterQrCodes(
    items: List<QrCodeEntity>,
    filter: OwnerFilter,
    query: String
): List<QrCodeEntity> {
    val trimmedQuery = query.trim()
    return items.filter { item ->
        val matchesOwner = when (filter) {
            OwnerFilter.ALL -> true
            OwnerFilter.MINE -> item.ownerType == OwnerType.MINE
            OwnerFilter.OTHERS -> item.ownerType == OwnerType.OTHERS
        }
        val matchesQuery = trimmedQuery.isEmpty() ||
            item.title.contains(trimmedQuery, ignoreCase = true) ||
            (item.ownerName?.contains(trimmedQuery, ignoreCase = true) == true) ||
            (item.decodedContent?.contains(trimmedQuery, ignoreCase = true) == true) ||
            (item.notes?.contains(trimmedQuery, ignoreCase = true) == true)
        matchesOwner && matchesQuery
    }
}
