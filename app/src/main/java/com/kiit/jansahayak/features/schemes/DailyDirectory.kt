package com.kiit.jansahayak.features.schemes

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.kiit.jansahayak.ui.theme.*

@Composable
internal fun DailyDirectoryButton(hindi: Boolean, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    FilledTonalButton(onClick = { visible = true }, modifier = modifier) {
        Text(if (hindi) "नई सरकारी सूची" else "Daily listings")
    }
    if (!visible) return
    val context = LocalContext.current
    var data by remember { mutableStateOf<Directory?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var linkError by remember { mutableStateOf(false) }

    LaunchedEffect(attempt) {
        failed = false
        data = null
        try {
            data = withContext(Dispatchers.IO) { downloadDirectory() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    Dialog(onDismissRequest = { visible = false },
        properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = HomeCream) {
            DailyDirectoryContent(data, failed, hindi, linkError,
                onBack = { visible = false },
                onRetry = { attempt++ },
                onOpen = { listing ->
                    linkError = runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, listing.link))
                    }.isFailure
                })
        }
    }
}
