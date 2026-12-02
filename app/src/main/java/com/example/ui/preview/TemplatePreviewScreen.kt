package com.example.ui.preview

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.pdf.PdfExportHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatePreviewScreen(
    viewModel: TemplatePreviewViewModel,
    onBackToEditor: () -> Unit
) {
    val previewState by viewModel.previewState.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showCustomizer by remember { mutableStateOf(false) }
    var showExportHub by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val ready = previewState as? PdfPreviewUiState.Ready ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            scope.launch {
                val res = PdfExportHelper.writePdfToDestinationUri(context, ready.pdfFile, destUri)
                res.onSuccess {
                    viewModel.showStatus("PDF saved to your selected storage location.")
                }.onFailure { err ->
                    viewModel.showStatus(err.localizedMessage ?: "Failed to save PDF.")
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBackToEditor) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                title = {
                    Column {
                        Text("PDF Studio", style = MaterialTheme.typography.titleMedium)
                        val ready = previewState as? PdfPreviewUiState.Ready
                        if (ready != null) {
                            Text(
                                text = "${ready.cv.styleConfig.baseLayout.displayName} • ${ready.pageBitmaps.size} page(s) • ${ready.cv.styleConfig.pageSize.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onBackToEditor) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit CV details")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showCustomizer = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("customize_template_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_customize))
                    }

                    Button(
                        onClick = { showExportHub = true },
                        enabled = previewState is PdfPreviewUiState.Ready,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("export_share_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        )
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_export_pdf))
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            when (val state = previewState) {
                PdfPreviewUiState.Loading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Typesetting PDF pages...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is PdfPreviewUiState.Error -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(state.message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { viewModel.loadAndRender() }) {
                            Text("Retry")
                        }
                    }
                }
                is PdfPreviewUiState.Ready -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        itemsIndexed(state.pageBitmaps) { index, bitmap ->
                            val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(aspect),
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.White,
                                    shadowElevation = 6.dp,
                                    border = BorderStroke(1.dp, Color(0xFFDAD3C6))
                                ) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "${stringResource(R.string.cd_pdf_page)} ${index + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = "PAGE ${index + 1} OF ${state.pageBitmaps.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val readyState = previewState as? PdfPreviewUiState.Ready
    if (showCustomizer && readyState != null) {
        TemplateCustomizerSheet(
            currentStyle = readyState.cv.styleConfig,
            activePresetId = readyState.cv.activePresetId,
            presets = presets,
            onApplyPreset = { viewModel.applyPreset(it) },
            onUpdateStyle = { viewModel.updateStyle(it) },
            onMoveSection = { idx, delta -> viewModel.moveSection(idx, delta) },
            onSaveCustomTemplate = { name, desc -> viewModel.saveAsCustomTemplate(name, desc) },
            onDismiss = { showCustomizer = false }
        )
    }

    if (showExportHub && readyState != null) {
        ExportHubSheet(
            suggestedFileName = PdfExportHelper.suggestedFileName(readyState.cv),
            onSaveToDeviceOrCloud = {
                showExportHub = false
                createDocumentLauncher.launch(PdfExportHelper.suggestedFileName(readyState.cv))
            },
            onSendViaEmail = {
                showExportHub = false
                PdfExportHelper.sharePdf(context, readyState.pdfFile, readyState.cv, emailFocus = true)
            },
            onShareViaApps = {
                showExportHub = false
                PdfExportHelper.sharePdf(context, readyState.pdfFile, readyState.cv, emailFocus = false)
            },
            onDismiss = { showExportHub = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExportHubSheet(
    suggestedFileName: String,
    onSaveToDeviceOrCloud: () -> Unit,
    onSendViaEmail: () -> Unit,
    onShareViaApps: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Export & Share PDF", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "File: $suggestedFileName",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            ExportActionCard(
                icon = Icons.Outlined.CloudUpload,
                title = stringResource(R.string.action_save_device_cloud),
                subtitle = "Save directly to Phone Downloads, Google Drive, OneDrive, or Dropbox",
                tag = "save_pdf_storage_button",
                onClick = onSaveToDeviceOrCloud
            )

            ExportActionCard(
                icon = Icons.Outlined.Email,
                title = stringResource(R.string.action_share_email),
                subtitle = "Attach your PDF to Gmail or any mail app for sending or saving a draft",
                tag = "share_pdf_email_button",
                onClick = onSendViaEmail
            )

            ExportActionCard(
                icon = Icons.Outlined.Share,
                title = stringResource(R.string.action_share_apps),
                subtitle = "Send via messaging apps, Nearby Share, or print services",
                tag = "share_pdf_apps_button",
                onClick = onShareViaApps
            )
        }
    }
}

@Composable
private fun ExportActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
