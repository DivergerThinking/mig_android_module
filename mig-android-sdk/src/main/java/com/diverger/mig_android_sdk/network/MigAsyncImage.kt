package com.diverger.mig_android_sdk.network

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage

/** AsyncImage over the SDK's HTTP stack (standard TLS + session cookie for private assets). */
@Composable
fun MigAsyncImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: Painter? = null,
    error: Painter? = null,
    onLoading: (() -> Unit)? = null,
    onSuccess: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier,
        imageLoader = MigHttp.imageLoader(context),
        contentScale = contentScale,
        placeholder = placeholder,
        error = error,
        onLoading = { onLoading?.invoke() },
        onSuccess = { onSuccess?.invoke() },
        onError = { Log.w("MIGNetwork", "Image load failed: ${it.result.throwable.javaClass.simpleName}") },
    )
}
