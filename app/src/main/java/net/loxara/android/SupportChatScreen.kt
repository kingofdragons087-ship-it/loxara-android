package net.loxara.android

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

private data class SupportAttachmentUi(val id: Int, val url: String)

private fun readSupportImageDimensions(context: Context, uri: Uri): Pair<Int, Int>? {
    return try {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        if (options.outWidth > 0 && options.outHeight > 0) options.outWidth to options.outHeight else null
    } catch (_: Exception) { null }
}

@Composable
private fun SupportImageThumbnail(context: Context, uri: Uri, onRemove: () -> Unit) {
    var dimensions by remember(uri) { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(uri) {
        dimensions = withContext(Dispatchers.IO) { readSupportImageDimensions(context, uri) }
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onRemove) { Text("إزالة الصورة") }
            Text("معاينة الصورة", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().heightIn(max = 220.dp),
            contentAlignment = Alignment.Center
        ) {
            val ratio = dimensions?.let { it.first.toFloat() / it.second.toFloat() } ?: (16f / 9f)
            val safeHeight = maxHeight.coerceAtLeast(1.dp)
            val displayWidth = if (maxWidth / ratio <= safeHeight) maxWidth else safeHeight * ratio
            val displayHeight = displayWidth / ratio
            AsyncImage(
                model = ImageRequest.Builder(context).data(uri).crossfade(true).build(),
                contentDescription = "معاينة الصورة قبل الإرسال",
                modifier = Modifier.size(displayWidth, displayHeight).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
                contentScale = ContentScale.Fit
            )
        }
        dimensions?.let { (width, height) ->
            Text("${width} × ${height}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
    }
}
private data class SupportMessageUi(val id: Int, val message: String, val sender: String, val createdAt: String, val attachments: List<SupportAttachmentUi>)

private suspend fun supportGet(path: String, token: String): JSONObject = withContext(Dispatchers.IO) {
    val connection = URL("https://www.loxara.net" + path).openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 20000
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Authorization", "Bearer " + token)
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
        if (status !in 200..299) throw IOException(json.optString("message", "تعذّر تحميل المحادثة (" + status + ")."))
        json
    } finally { connection.disconnect() }
}

private suspend fun supportSend(context: Context, token: String, message: String, imageUri: Uri?): JSONObject = withContext(Dispatchers.IO) {
    val boundary = "----LOXARA" + System.currentTimeMillis()
    val imageBytes = imageUri?.let { uri ->
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: throw IOException("تعذّرت قراءة الصورة.")
    }
    if (imageBytes != null && imageBytes.size > 10 * 1024 * 1024) throw IOException("حجم الصورة يتجاوز 10 ميغابايت.")
    val output = ByteArrayOutputStream()
    fun write(value: String) { output.write(value.toByteArray(Charsets.UTF_8)) }
    if (message.isNotBlank()) {
        write("--" + boundary + "\r\n")
        write("Content-Disposition: form-data; name=\"message\"\r\n\r\n")
        write(message)
        write("\r\n")
    }
    if (imageBytes != null) {
        val mime = context.contentResolver.getType(imageUri!!) ?: "image/jpeg"
        write("--" + boundary + "\r\n")
        write("Content-Disposition: form-data; name=\"image\"; filename=\"support-image\"\r\n")
        write("Content-Type: " + mime + "\r\n\r\n")
        output.write(imageBytes)
        write("\r\n")
    }
    write("--" + boundary + "--\r\n")
    val connection = URL("https://www.loxara.net/api/mobile/support/messages").openConnection() as HttpURLConnection
    try {
        connection.requestMethod = "POST"
        connection.connectTimeout = 20000
        connection.readTimeout = 30000
        connection.doOutput = true
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("Authorization", "Bearer " + token)
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary)
        connection.setRequestProperty("User-Agent", "LOXARA-PRO-Android/2.3.0")
        connection.outputStream.use { it.write(output.toByteArray()) }
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        val json = runCatching { JSONObject(body) }.getOrElse { JSONObject() }
        if (status !in 200..299) throw IOException(json.optString("message", "تعذّر إرسال الرسالة (" + status + ")."))
        json
    } finally { connection.disconnect() }
}

private fun parseSupportMessage(json: JSONObject): SupportMessageUi {
    val attachmentsJson = json.optJSONArray("attachments")
    val attachments = buildList {
        if (attachmentsJson != null) for (i in 0 until attachmentsJson.length()) {
            val item = attachmentsJson.optJSONObject(i) ?: continue
            val url = item.optString("url")
            if (url.startsWith("https://www.loxara.net/")) add(SupportAttachmentUi(item.optInt("id"), url))
        }
    }
    return SupportMessageUi(json.optInt("id"), json.optString("message"), json.optString("sender_type"), json.optString("created_at"), attachments)
}

@Composable
internal fun SupportChatScreen(token: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf<List<SupportMessageUi>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var selectedImage by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { selectedImage = it }
    val scroll = rememberScrollState()

    LaunchedEffect(token) {
        if (token.isNullOrBlank()) {
            loading = false
            error = "سجّل الدخول عبر Google لاستخدام الدعم."
            return@LaunchedEffect
        }
        try {
            val first = supportGet("/api/mobile/support", token)
            messages = first.optJSONArray("messages")?.let { array ->
                buildList { for (i in 0 until array.length()) array.optJSONObject(i)?.let { add(parseSupportMessage(it)) } }
            } ?: emptyList()
            loading = false
            while (true) {
                delay(5000)
                val after = messages.lastOrNull()?.id ?: first.optInt("latest_id")
                try {
                    val update = supportGet("/api/mobile/support/messages?after=" + after, token)
                    val array = update.optJSONArray("messages")
                    if (array != null && array.length() > 0) {
                        val incoming = buildList { for (i in 0 until array.length()) array.optJSONObject(i)?.let { add(parseSupportMessage(it)) } }
                        messages = (messages + incoming).distinctBy { it.id }.sortedBy { it.id }.takeLast(100)
                    }
                    error = null
                } catch (pollError: Exception) {
                    error = pollError.message ?: "تعذّر تحديث المحادثة."
                }
            }
        } catch (e: Exception) {
            loading = false
            error = e.message ?: "تعذّر الاتصال بخدمة الدعم."
        }
    }

    LaunchedEffect(messages.size) { scroll.animateScrollTo(scroll.maxValue) }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.End) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("رجوع") }
            Column(horizontalAlignment = Alignment.End) {
                Text("الدعم والمساعدة", color = MaterialTheme.colorScheme.primary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text("تواصل مباشرة مع فريق LOXARA", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (loading) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (messages.isEmpty()) Text("مرحبًا بك. اكتب رسالتك وسيقوم فريق الدعم بالرد عليك هنا.", Modifier.fillMaxWidth(), textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
                messages.forEach { item ->
                    val mine = item.sender == "user"
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.Start else Arrangement.End) {
                        Card(
                            modifier = Modifier.widthIn(max = 310.dp),
                            colors = CardDefaults.cardColors(containerColor = if (mine) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                                Text(if (mine) "أنت" else "دعم LOXARA", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                                if (item.message.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(item.message, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.End)
                                }
                                item.attachments.forEach { attachment ->
                                    Spacer(Modifier.height(8.dp))
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(attachment.url).addHeader("Authorization", "Bearer " + token).crossfade(true).build(),
                                        contentDescription = "صورة مرفقة",
                                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).clip(RoundedCornerShape(10.dp)),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(item.createdAt.take(16).replace("T", " "), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        error?.let { Text(it, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.End, fontSize = 12.sp) }
        info?.let { Text(it, Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.End, fontSize = 12.sp) }
        selectedImage?.let { uri ->
            Spacer(Modifier.height(8.dp))
            SupportImageThumbnail(context, uri) { selectedImage = null }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !sending && token != null) { Text("صورة") }
            OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.weight(1f), placeholder = { Text("اكتب رسالتك...") }, maxLines = 4)
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val auth = token ?: return@Button
                val text = draft.trim()
                val image = selectedImage
                if (text.isBlank() && image == null) error = "اكتب رسالة أو اختر صورة."
                else scope.launch {
                    sending = true
                    error = null
                    info = null
                    try {
                        val response = supportSend(context, auth, text, image)
                        response.optJSONObject("message")?.let { sent ->
                            messages = (messages + parseSupportMessage(sent)).distinctBy { it.id }.sortedBy { it.id }.takeLast(100)
                        }
                        draft = ""
                        selectedImage = null
                        info = "تم إرسال رسالتك."
                    } catch (e: Exception) {
                        error = e.message ?: "تعذّر إرسال الرسالة."
                    } finally { sending = false }
                }
            },
            enabled = !sending && token != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (sending) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            else Text("إرسال الرسالة", fontWeight = FontWeight.Bold)
        }
    }
}
