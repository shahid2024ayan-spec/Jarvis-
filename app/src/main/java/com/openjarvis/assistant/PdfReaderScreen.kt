package com.openjarvis.assistant

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfReaderScreen(context: Context, onBack: () -> Unit) {
    val appContext = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var pageIndex by remember { mutableStateOf(0) }
    var pageCount by remember { mutableStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var extractedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Choose a PDF stored on your phone.") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        selectedUri = uri
        pageIndex = 0
        pageCount = 0
        pageBitmap = null
        extractedText = ""
        status = if (uri == null) "No PDF selected." else "Opening PDF…"
    }

    LaunchedEffect(selectedUri, pageIndex) {
        val uri = selectedUri ?: return@LaunchedEffect
        status = "Rendering page…"
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val descriptor: ParcelFileDescriptor = requireNotNull(context.contentResolver.openFileDescriptor(uri, "r"))
                descriptor.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        require(renderer.pageCount > 0) { "This PDF has no pages." }
                        require(pageIndex in 0 until renderer.pageCount) { "Page is outside this document." }
                        renderer.openPage(pageIndex).use { page ->
                            val scale = minOf(2.0f, 1600f / maxOf(page.width, page.height))
                            val bitmap = Bitmap.createBitmap(
                                (page.width * scale).toInt().coerceAtLeast(1),
                                (page.height * scale).toInt().coerceAtLeast(1),
                                Bitmap.Config.ARGB_8888
                            )
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            Triple(bitmap, renderer.pageCount, "PDF opened.")
                        }
                    }
                }
            }
        }
        result.onSuccess { (bitmap, count, message) ->
            pageBitmap = bitmap
            pageCount = count
            extractedText = ""
            status = message
        }.onFailure {
            pageBitmap = null
            status = "Could not read PDF: ${it.localizedMessage ?: "unknown error"}"
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("JARVIS DOCUMENTS", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("PDF reader + text extraction", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Color(0xFF9EACC0), fontSize = 12.sp)
            Button(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (selectedUri == null) "Choose PDF" else "Open another PDF")
            }
            pageBitmap?.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                )
            } ?: Text(
                "Your selected PDF page will appear here. Files are opened through Android's document picker.",
                color = Color.White,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(12.dp)
            )
            if (pageCount > 0) {
                Text("Page ${pageIndex + 1} of $pageCount", color = Color.White)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) },
                        enabled = pageIndex > 0,
                        modifier = Modifier.weight(1f)
                    ) { Text("Previous") }
                    Button(
                        onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) },
                        enabled = pageIndex < pageCount - 1,
                        modifier = Modifier.weight(1f)
                    ) { Text("Next") }
                }
                Button(
                    onClick = {
                        val bitmap = pageBitmap
                        if (bitmap != null) {
                            status = "Extracting printed text from this page…"
                            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                                .addOnSuccessListener { result ->
                                    extractedText = result.text.ifBlank { "No readable printed text found on this page." }
                                    status = "Page text extraction complete."
                                    recognizer.close()
                                }
                                .addOnFailureListener { error ->
                                    status = "Text extraction failed: ${error.localizedMessage ?: "unknown error"}"
                                    recognizer.close()
                                }
                        }
                    },
                    enabled = pageBitmap != null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Extract text from this page") }
            }
            if (extractedText.isNotBlank()) {
                Text("Extracted page text", color = Color(0xFF62D9FF), fontWeight = FontWeight.SemiBold)
                Text(extractedText, color = Color.White, modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()))
                OutlinedButton(onClick = {
                    val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Jarvis PDF page text", extractedText))
                    status = "Extracted text copied to clipboard."
                }, modifier = Modifier.fillMaxWidth()) { Text("Copy extracted text") }
            }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Jarvis") }
        }
    }
}
