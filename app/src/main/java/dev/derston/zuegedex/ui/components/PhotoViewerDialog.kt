package dev.derston.zuegedex.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.derston.zuegedex.R
import kotlinx.coroutines.launch
import java.io.File

private const val MIN_ZOOM = 1f
private const val DOUBLE_TAP_ZOOM = 2.5f
private const val MAX_ZOOM = 5f

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhotoViewerDialog(
    file: File,
    contentDescription: String?,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(MIN_ZOOM) }
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val offsetSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Offset>()

    fun clampOffset(target: Offset, currentScale: Float): Offset {
        if (currentScale <= MIN_ZOOM || containerSize == IntSize.Zero) return Offset.Zero
        val maxX = (containerSize.width * (currentScale - 1f)) / 2f
        val maxY = (containerSize.height * (currentScale - 1f)) / 2f
        return Offset(
            x = target.x.coerceIn(-maxX, maxX),
            y = target.y.coerceIn(-maxY, maxY)
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = MaterialTheme.colorScheme.scrim,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { containerSize = it }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                val targetScale = if (scale.value > MIN_ZOOM) MIN_ZOOM else DOUBLE_TAP_ZOOM
                                scope.launch {
                                    scale.animateTo(targetScale, animationSpec = spatialSpec)
                                }
                                if (targetScale == MIN_ZOOM) {
                                    scope.launch {
                                        offset.animateTo(Offset.Zero, animationSpec = offsetSpec)
                                    }
                                }
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale.value * zoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val newOffset = clampOffset(offset.value + pan, newScale)
                            scope.launch {
                                scale.snapTo(newScale)
                                offset.snapTo(newOffset)
                            }
                        }
                    }
            ) {
                LocalPhotoImage(
                    file = file,
                    contentDescription = contentDescription,
                    maxSizePx = 1600,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale.value
                            scaleY = scale.value
                            translationX = offset.value.x
                            translationY = offset.value.y
                        }
                )

                FilledTonalIconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
            }
        }
    }
}
