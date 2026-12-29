package io.github.el_ermitanho.emperador.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.el_ermitanho.emperador.app.nucleo.Categorias
import io.github.el_ermitanho.emperador.app.nucleo.Gemini
import io.github.el_ermitanho.emperador.app.nucleo.Habitacion
import io.github.el_ermitanho.emperador.app.nucleo.Inventario
import java.io.File

internal val SUGERENCIAS = listOf("Sala", "Comedor", "Cocina", "Habitación principal", "Habitación", "Baño", "Estudio", "Patio", "Garaje", "Zona de ropas")

@Composable
fun App(e: Estado, vm: EmperadorViewModel, carpetaFotos: File, acciones: Acciones) {
    val snack = remember { SnackbarHostState() }
    LaunchedEffect(e.mensaje) {
        e.mensaje?.let {
            snack.showSnackbar(it)
            vm.avisar(null)
        }
    }
    var ajustes by rememberSaveable { mutableStateOf(false) }
    var verSol by rememberSaveable { mutableStateOf(false) }
    val h = e.abierta?.let { e.casa.habitacion(it) }
    if (verSol) {
        PantallaSol(e, acciones, onCerrar = { verSol = false })
    } else if (h != null) {
        BackHandler { vm.abrir(null) }
        PantallaHabitacion(h, e, vm, carpetaFotos, acciones, snack, abrirAjustes = { ajustes = true })
    } else {
        PantallaCasa(e, vm, carpetaFotos, acciones, snack, abrirAjustes = { ajustes = true }, abrirSol = { verSol = true })
    }
    if (ajustes) DialogoAjustes(e, onGuardar = { clave, modelo -> vm.guardarAjustes(clave, modelo); ajustes = false }, onCerrar = { ajustes = false })
}

// ===================== la casa =====================

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PantallaCasa(e: Estado, vm: EmperadorViewModel, carpetaFotos: File, acciones: Acciones, snack: SnackbarHostState, abrirAjustes: () -> Unit, abrirSol: () -> Unit) {
    var nueva by rememberSaveable { mutableStateOf(false) }
    var renombrar by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column(Modifier.clickable { renombrar = true }) {
                        Text("IV · El Emperador", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Text(e.casa.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    Box {
                        TextButton(onClick = { menu = true }, enabled = e.casa.habitaciones.isNotEmpty()) { Text("Exportar") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Enviar a Claude (texto)") }, onClick = { menu = false; acciones.compartirTexto(Inventario.markdown(e.casa)) })
                            DropdownMenuItem(text = { Text("Copiar como texto") }, onClick = { menu = false; acciones.copiarTexto(Inventario.markdown(e.casa)) })
                            DropdownMenuItem(text = { Text("Hoja de cálculo (CSV)") }, onClick = { menu = false; acciones.compartirCsv() })
                            DropdownMenuItem(text = { Text("Datos completos (JSON)") }, onClick = { menu = false; acciones.compartirJson() })
                        }
                    }
                    TextButton(onClick = abrirAjustes) { Text("⚙", style = MaterialTheme.typography.titleLarge) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = { ExtendedFloatingActionButton(onClick = { nueva = true }) { Text("+ Habitación") } },
        snackbarHost = { SnackbarHost(snack) },
    ) { pad ->
        LazyColumn(Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!e.hayClave) item {
                Aviso("Para reconocer objetos en las fotos hace falta una clave gratuita de Gemini (aistudio.google.com/apikey). Pégala en ⚙.", "Abrir ajustes", abrirAjustes)
            }
            if (e.casa.habitaciones.isEmpty()) item {
                Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Tu casa está vacía", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Agrega una habitación, tómale fotos desde varios ángulos y Gemini hará la lista de lo que hay. Tú revisas y corriges.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (e.casa.habitaciones.isNotEmpty()) item { TarjetaUbicacion(e, vm, acciones, abrirSol) }
            items(e.casa.habitaciones, key = { it.id }) { h -> TarjetaHabitacion(h, carpetaFotos, e.analizando == h.id) { vm.abrir(h.id) } }
            val resumen = Inventario.porCategoria(e.casa)
            if (resumen.isNotEmpty()) item {
                Column(Modifier.padding(top = 8.dp)) {
                    Text("En toda la casa: ${e.casa.habitaciones.sumOf { it.totalObjetos }} objetos", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        resumen.forEach { (k, n) -> SuggestionChip(onClick = {}, label = { Text("${Categorias.nombre(k)} $n") }) }
                    }
                }
            }
        }
    }
    if (nueva) DialogoNombre("Nueva habitación", "", SUGERENCIAS, onListo = { vm.nuevaHabitacion(it); nueva = false }, onCerrar = { nueva = false })
    if (renombrar) DialogoNombre("Nombre de la casa", e.casa.nombre, emptyList(), onListo = { vm.renombrarCasa(it); renombrar = false }, onCerrar = { renombrar = false })
}

@Composable
private fun TarjetaHabitacion(h: Habitacion, carpetaFotos: File, analizando: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val primera = h.fotos.firstOrNull()
            if (primera != null) FotoMini(File(carpetaFotos, primera), 64)
            else Box(Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                Text("📷", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(h.nombre, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val partes = buildList {
                    add(if (h.objetos.isEmpty()) "Sin objetos" else "${h.totalObjetos} objetos")
                    add("${h.fotos.size} foto${if (h.fotos.size == 1) "" else "s"}")
                    if (h.sinRevisar > 0) add("${h.sinRevisar} sin revisar")
                }
                Text(partes.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (analizando) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

// ===================== una habitación =====================
