package io.github.el_ermitanho.emperador.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.el_ermitanho.emperador.app.datos.Fotos
import io.github.el_ermitanho.emperador.app.nucleo.Categorias
import io.github.el_ermitanho.emperador.app.nucleo.Gemini
import io.github.el_ermitanho.emperador.app.nucleo.Habitacion
import io.github.el_ermitanho.emperador.app.nucleo.Inventario
import io.github.el_ermitanho.emperador.app.nucleo.Objeto
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantallaHabitacion(h: Habitacion, e: Estado, vm: EmperadorViewModel, carpetaFotos: File, acciones: Acciones, snack: SnackbarHostState, abrirAjustes: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var renombrar by rememberSaveable { mutableStateOf(false) }
    var borrar by rememberSaveable { mutableStateOf(false) }
    var editando by remember { mutableStateOf<Objeto?>(null) }
    var verFoto by rememberSaveable { mutableStateOf<String?>(null) }
    val analizando = e.analizando == h.id
    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = { TextButton(onClick = { vm.abrir(null) }) { Text("←", style = MaterialTheme.typography.titleLarge) } },
                title = { Text(h.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { renombrar = true }) },
                actions = {
                    Box {
                        TextButton(onClick = { menu = true }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Cambiar nombre") }, onClick = { menu = false; renombrar = true })
                            DropdownMenuItem(text = { Text("Subir en la lista") }, onClick = { menu = false; vm.mover(h.id, -1) })
                            DropdownMenuItem(text = { Text("Bajar en la lista") }, onClick = { menu = false; vm.mover(h.id, 1) })
                            DropdownMenuItem(text = { Text("Ajustes de Gemini") }, onClick = { menu = false; abrirAjustes() })
                            HorizontalDivider()
                            DropdownMenuItem(text = { Text("Borrar habitación", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; borrar = true })
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // --- fotos ---
            item {
                Text("Fotos", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                if (h.fotos.isEmpty()) {
                    Text(
                        "Toma 3 a 6 fotos desde las esquinas, que se vea cada pared. Con buena luz Gemini reconoce más.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(h.fotos, key = { it }) { f -> Box(Modifier.clickable { verFoto = f }) { FotoMini(File(carpetaFotos, f), 96) } }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilledTonalButton(onClick = { acciones.camara(h.id) }, enabled = !e.importando) { Text("📷 Tomar foto") }
                    OutlinedButton(onClick = { acciones.galeria(h.id) }, enabled = !e.importando) { Text("Galería") }
                    if (e.importando) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                }
            }
            // --- Gemini ---
            item {
                Spacer(Modifier.height(4.dp))
                Button(onClick = { vm.analizar(h.id) }, enabled = !analizando && e.analizando == null && h.fotos.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    if (analizando) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(10.dp))
                        Text("Gemini está mirando las fotos…")
                    } else {
                        Text(if (h.analizada == null) "Reconocer objetos con Gemini" else "Buscar objetos que falten")
                    }
                }
                val detalle = buildList {
                    h.analizada?.let { add("Último análisis: ${it.replace('T', ' ')}") }
                    if (h.fotos.size > Gemini.MAX_FOTOS) add("se envían las ${Gemini.MAX_FOTOS} fotos más recientes")
                }
                if (detalle.isNotEmpty()) Text(detalle.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // --- sugerencias pendientes ---
            if (h.sinRevisar > 0) item {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("${h.sinRevisar} sugerido${if (h.sinRevisar == 1) "" else "s"} por Gemini sin revisar", fontWeight = FontWeight.SemiBold)
                        Text("Toca uno para corregirlo, o ✓ para aceptarlo tal cual.", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { vm.confirmarTodos(h.id) }) { Text("Aceptar todos") }
                            TextButton(onClick = { vm.descartarSugeridos(h.id) }) { Text("Descartar sugeridos") }
                        }
                    }
                }
            }
            // --- orientación (soleamiento) ---
            item { SeccionOrientacion(h, e, vm) }
            // --- objetos por categoría ---
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Objetos (${h.totalObjetos})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { editando = Objeto(nombre = "") }) { Text("+ Agregar") }
                }
            }
            var categoria: String? = null
            for (o in Inventario.ordenados(h.objetos)) {
                if (o.categoria != categoria) {
                    categoria = o.categoria
                    val titulo = Categorias.nombre(o.categoria)
                    item(key = "cat-${o.categoria}") {
                        Text(titulo, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                item(key = o.id) { FilaObjeto(o, onEditar = { editando = o }, onAceptar = { vm.confirmar(h.id, o.id) }) }
            }
            if (h.objetos.isEmpty()) item {
                Text("Todavía no hay objetos. Usa Gemini con las fotos o agrégalos a mano.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // --- notas ---
            item {
                var notas by remember(h.id) { mutableStateOf(h.notas) }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = notas, onValueChange = { notas = it; vm.notas(h.id, it) },
                    label = { Text("Notas de la habitación") }, modifier = Modifier.fillMaxWidth(), minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
            }
        }
    }
    editando?.let { o ->
        DialogoObjeto(o, carpetaFotos, nuevo = h.objetos.none { it.id == o.id },
            onGuardar = { vm.guardarObjeto(h.id, it); editando = null },
            onBorrar = { vm.borrarObjeto(h.id, o.id); editando = null },
            onCerrar = { editando = null })
    }
    verFoto?.let { f ->
        AlertDialog(
            onDismissRequest = { verFoto = null },
            text = { FotoMini(File(carpetaFotos, f), 900, Modifier.fillMaxWidth()) },
            confirmButton = { TextButton(onClick = { verFoto = null }) { Text("Cerrar") } },
            dismissButton = { TextButton(onClick = { vm.quitarFoto(h.id, f); verFoto = null }) { Text("Quitar foto", color = MaterialTheme.colorScheme.error) } },
        )
    }
    if (renombrar) DialogoNombre("Nombre de la habitación", h.nombre, SUGERENCIAS, onListo = { vm.renombrar(h.id, it); renombrar = false }, onCerrar = { renombrar = false })
    if (borrar) AlertDialog(
        onDismissRequest = { borrar = false },
        title = { Text("¿Borrar «${h.nombre}»?") },
        text = { Text("Se borran sus ${h.fotos.size} fotos y ${h.objetos.size} objetos de la app. No se puede deshacer.") },
        confirmButton = { TextButton(onClick = { borrar = false; vm.borrarHabitacion(h.id) }) { Text("Borrar", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { borrar = false }) { Text("Cancelar") } },
    )
}

@Composable
private fun FilaObjeto(o: Objeto, onEditar: () -> Unit, onAceptar: () -> Unit) {
    val fondo = if (o.confirmado) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
    Card(Modifier.fillMaxWidth().clickable(onClick = onEditar), colors = CardDefaults.cardColors(containerColor = fondo)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(o.nombre + if (o.cantidad > 1) "  ×${o.cantidad}" else "", style = MaterialTheme.typography.bodyLarge)
                val extra = listOf(o.ubicacion, o.notas).filter { it.isNotBlank() }.joinToString(" · ")
                if (extra.isNotEmpty()) Text(extra, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!o.confirmado) {
                Text("sugerido", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                TextButton(onClick = onAceptar) { Text("✓", style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

// ===================== diálogos =====================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DialogoObjeto(o: Objeto, carpetaFotos: File, nuevo: Boolean, onGuardar: (Objeto) -> Unit, onBorrar: () -> Unit, onCerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(o.nombre) }
    var categoria by remember { mutableStateOf(o.categoria) }
    var cantidad by remember { mutableStateOf(o.cantidad) }
    var ubicacion by remember { mutableStateOf(o.ubicacion) }
    var notas by remember { mutableStateOf(o.notas) }
    var menuCat by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(if (nuevo) "Agregar objeto" else "Objeto") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                o.foto?.let { FotoMini(File(carpetaFotos, it), 480, Modifier.fillMaxWidth().height(140.dp)) }
                OutlinedTextField(nombre, { nombre = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                Box {
                    OutlinedButton(onClick = { menuCat = true }, modifier = Modifier.fillMaxWidth()) { Text("Categoría: ${Categorias.nombre(categoria)}") }
                    DropdownMenu(expanded = menuCat, onDismissRequest = { menuCat = false }) {
                        Categorias.TODAS.forEach { (k, n) -> DropdownMenuItem(text = { Text(n) }, onClick = { categoria = k; menuCat = false }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Cantidad", modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { if (cantidad > 1) cantidad-- }) { Text("−") }
                    Text("$cantidad", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 14.dp))
                    OutlinedButton(onClick = { cantidad++ }) { Text("+") }
                }
                OutlinedTextField(ubicacion, { ubicacion = it }, label = { Text("Dónde está (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notas, { notas = it }, label = { Text("Notas (marca, estado…)") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = nombre.isNotBlank(), onClick = {
                onGuardar(o.copy(nombre = nombre.trim(), categoria = categoria, cantidad = cantidad, ubicacion = ubicacion.trim(), notas = notas.trim()))
            }) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                if (!nuevo) TextButton(onClick = onBorrar) { Text("Borrar", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onCerrar) { Text("Cancelar") }
            }
        },
    )
}
