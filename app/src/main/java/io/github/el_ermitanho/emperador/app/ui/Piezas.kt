package io.github.el_ermitanho.emperador.app.ui

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.el_ermitanho.emperador.app.datos.Fotos
import io.github.el_ermitanho.emperador.app.nucleo.Gemini
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DialogoNombre(titulo: String, inicial: String, sugerencias: List<String>, onListo: (String) -> Unit, onCerrar: () -> Unit) {
    var texto by rememberSaveable { mutableStateOf(inicial) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(titulo) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(texto, { texto = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                if (sugerencias.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sugerencias.forEach { s -> AssistChip(onClick = { texto = s }, label = { Text(s) }) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onListo(texto) }, enabled = texto.isNotBlank()) { Text("Listo") } },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}

@Composable
internal fun DialogoAjustes(e: Estado, onGuardar: (String?, String) -> Unit, onCerrar: () -> Unit) {
    var clave by remember { mutableStateOf("") }
    var borrarClave by remember { mutableStateOf(false) }
    var modelo by remember { mutableStateOf(e.modelo) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Ajustes") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (e.hayClave) "Clave de Gemini guardada (cifrada en el teléfono). Pega otra solo si quieres cambiarla."
                    else "Crea una clave gratuita en aistudio.google.com/apikey y pégala aquí. Se guarda cifrada en el teléfono.",
                    style = MaterialTheme.typography.bodySmall,
                )
                OutlinedTextField(clave, { clave = it; borrarClave = false }, label = { Text("Clave de Gemini") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth())
                if (e.hayClave) TextButton(onClick = { borrarClave = true; clave = "" }) { Text(if (borrarClave) "La clave se borrará al guardar" else "Borrar la clave guardada") }
                OutlinedTextField(modelo, { modelo = it }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    "Privacidad: las fotos de la habitación que analizas se envían a Google (Gemini) con tu clave. " +
                        "Las fotos quedan en el teléfono sin ubicación GPS.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onGuardar(if (borrarClave) "" else clave.ifBlank { null }, modelo.ifBlank { Gemini.MODELO }) }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}

@Composable
internal fun Aviso(texto: String, boton: String, onClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text(texto, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onClick) { Text(boton) }
        }
    }
}

// ===================== fotos =====================

private object Miniaturas {
    val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }
}

@Composable
internal fun FotoMini(archivo: File, lado: Int, modifier: Modifier = Modifier.size(lado.dp)) {
    val clave = "${archivo.path}@$lado"
    val bmp by produceState(Miniaturas.cache.get(clave), clave) {
        if (value == null) value = withContext(Dispatchers.IO) { Fotos.miniatura(archivo, lado * 2)?.also { Miniaturas.cache.put(clave, it) } }
    }
    val forma = RoundedCornerShape(10.dp)
    val b = bmp
    if (b != null) {
        Image(b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier.clip(forma))
    } else {
        Box(modifier.clip(forma).background(MaterialTheme.colorScheme.surfaceVariant))
    }
}
