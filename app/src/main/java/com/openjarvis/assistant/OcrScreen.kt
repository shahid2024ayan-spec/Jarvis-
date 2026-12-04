package com.openjarvis.assistant

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

@Composable
fun OcrScreen(context: Context, onBack: () -> Unit) {
    val appContext = LocalContext.current
    var extracted by remember { mutableStateOf("Choose an image to extract printed text. Processing happens on-device.") }
    var status by remember { mutableStateOf("Ready") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedUri = uri
        if (uri == null) {
            status = "No image selected."
        } else {
            status = "Reading image…"
            runCatching { InputImage.fromFilePath(context, uri) }
                .onSuccess { image ->
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    recognizer.process(image)
                        .addOnSuccessListener { result ->
                            extracted = result.text.ifBlank { "No readable printed text found in this image." }
                            status = "Scan complete. ${result.textBlocks.size} text blocks found."
                            recognizer.close()
                        }
                        .addOnFailureListener { error ->
                            status = "OCR failed: ${error.localizedMessage ?: "unknown error"}"
                            recognizer.close()
                        }
                }
                .onFailure { status = "Could not open image: ${it.localizedMessage ?: "unknown error"}" }
        }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFF080D18)) {
        Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("JARVIS VISION", color = Color(0xFF62D9FF), fontWeight = FontWeight.Bold)
            Text("Image text scanner", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(status, color = Color(0xFF9EACC0), fontSize = 12.sp)
            Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                Text(if (selectedUri == null) "Choose image" else "Choose another image")
            }
            Text("Extracted text", color = Color(0xFF62D9FF), fontWeight = FontWeight.SemiBold)
            Text(extracted, color = Color.White, modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()))
            OutlinedButton(onClick = {
                if (extracted.isNotBlank()) {
                    val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Jarvis OCR text", extracted))
                    status = "Extracted text copied to clipboard."
                }
            }, enabled = extracted.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Copy extracted text") }
            OutlinedButton(onClick = { extracted = ""; status = "Text cleared." }, modifier = Modifier.fillMaxWidth()) {
                Text("Clear result")
            }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Jarvis") }
        }
    }
}
