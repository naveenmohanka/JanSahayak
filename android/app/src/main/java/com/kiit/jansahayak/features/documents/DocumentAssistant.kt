package com.kiit.jansahayak.features.documents

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kiit.jansahayak.data.model.Scheme
import com.kiit.jansahayak.features.schemes.OfficialCatalogueLink
import com.kiit.jansahayak.ui.components.CivicIcon
import com.kiit.jansahayak.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun Scheme.documentNeeds(): List<DocumentNeed> {
    val structured = assessmentDetails?.requiredDocumentDetails.orEmpty().map {
        DocumentNeed(it.name, it.mandatory, it.applicability)
    }
    return (structured + requiredDocuments.map { DocumentNeed(it) })
        .filter { it.name.isNotBlank() }.distinctBy { it.name.trim().lowercase() }
}

@Composable
internal fun DocumentAssistantButton(
    scheme: Scheme, hi: Boolean, enabled: Boolean = true, onOpen: () -> Unit = {}
) = DocumentAssistantButton(scheme.id, scheme.name, scheme.documentNeeds(),
    scheme.officialUrl, hi, enabled, onOpen)

@Composable
internal fun DocumentAssistantButton(
    id: String, name: String, needs: List<DocumentNeed>, source: String?, hi: Boolean,
    enabled: Boolean = true, onOpen: () -> Unit = {}
) {
    if (needs.isEmpty()) return
    key(id, needs) {
        var show by rememberSaveable { mutableStateOf(false) }
        FilledTonalButton(onClick = { onOpen(); show = true }, enabled = enabled,
            modifier = Modifier.fillMaxWidth().testTag("document_assistant_$id"),
            colors = ButtonDefaults.filledTonalButtonColors(containerColor = CivicMint, contentColor = CivicDeep)) {
            CivicIcon("schemes", CivicGreen, Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(if (hi) "दस्तावेज़ मिलाएँ" else "Check my documents")
        }
        if (show) Dialog(onDismissRequest = { show = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)) {
            DocumentAssistant(name, needs, source, hi) { show = false }
        }
    }
}

@Composable
private fun DocumentAssistant(
    name: String, needs: List<DocumentNeed>, source: String?, hi: Boolean, close: () -> Unit
) {
    val resolver = LocalContext.current.applicationContext.contentResolver
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<ScanResult?>(null) }
    // Save only positions during rotation, never the selected URI, image or recognized text.
    var ready by rememberSaveable { mutableStateOf(intArrayOf()) }
    val list = rememberLazyListState()
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) {
            result = ScanResult(ScanState.READING)
            scope.launch {
                result = try {
                    scanPhoto(resolver, uri, needs)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    ScanResult(ScanState.ERROR)
                }
            }
        }
    }
    val busy = result?.state == ScanState.READING
    fun change(index: Int, marked: Boolean) {
        ready = if (marked) (ready.toSet() + index).toIntArray() else ready.filterNot { it == index }.toIntArray()
        if (result?.position == index) result = null
    }
    LaunchedEffect(result) { if (result != null) list.scrollToItem(1) }
    Surface(Modifier.fillMaxSize(), color = CivicPaper) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(if (hi) "दस्तावेज़ सहायक" else "Document assistant", Modifier.weight(1f),
                    style = MaterialTheme.typography.titleLarge, color = CivicDeep)
                TextButton(onClick = close, modifier = Modifier.testTag("documents_close")) {
                    Text(if (hi) "बंद करें" else "Close", color = CivicGreen)
                }
            }
            LazyColumn(state = list, modifier = Modifier.weight(1f).testTag("document_list"),
                contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Surface(color = CivicDeep, shape = RoundedCornerShape(22.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(if (hi) "${ready.size} तैयार · ${needs.size - ready.size} की जाँच बाकी"
                                else "${ready.size} ready · ${needs.size - ready.size} to review",
                                color = CivicGold, style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.testTag("document_progress"))
                            LinearProgressIndicator(progress = { ready.size.toFloat() / needs.size },
                                modifier = Modifier.fillMaxWidth(), color = CivicGold, trackColor = CivicGreen)
                        }
                    }
                }
                item {
                    DocumentScanPanel(result, needs, ready, hi,
                        pick = {
                            try {
                                picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                            } catch (_: Exception) {
                                result = ScanResult(ScanState.ERROR)
                            }
                        },
                        confirm = { change(it, true) }, dismiss = { result = null })
                }
                item {
                    Text(if (hi) "आपकी सूची" else "Your checklist", color = CivicDeep,
                        style = MaterialTheme.typography.titleMedium)
                    Text(if (hi) "लागू दस्तावेज़ तैयार होने पर टिक करें। सूची बंद करने पर टिक हट जाएँगे।"
                        else "Tick the items you have, where applicable. Checks reset when you close this list.",
                        color = CivicMuted, style = MaterialTheme.typography.bodySmall)
                }
                itemsIndexed(needs) { index, need ->
                    DocumentRow(need, index, index in ready, hi) { change(index, it) }
                }
                item {
                    OfficialCatalogueLink(source, if (hi) "आधिकारिक सूची जाँचें" else "Check official requirements", hi)
                    if (ready.isNotEmpty()) TextButton(enabled = !busy, onClick = {
                        ready = intArrayOf()
                        result = null
                    }) { Text(if (hi) "सभी टिक हटाएँ" else "Clear checks") }
                }
            }
        }
    }
}
