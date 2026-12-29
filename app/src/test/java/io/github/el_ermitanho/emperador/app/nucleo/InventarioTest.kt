package io.github.el_ermitanho.emperador.app.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class InventarioTest {
    private val bogota = ZoneId.of("America/Bogota")
    private fun casa(vararg objetos: Objeto) = Casa("Casa", listOf(Habitacion(id = "h", nombre = "Sala", objetos = objetos.toList())))

    @Test fun ordenaPorCategoriaYNombreSinTildes() {
        val o = Inventario.ordenados(listOf(
            Objeto(nombre = "Zapatero", categoria = "rara"), Objeto(nombre = "Televisor", categoria = "electronica"),
            Objeto(nombre = "Órgano", categoria = "muebles"), Objeto(nombre = "Mesa", categoria = "muebles"),
        ))
        assertEquals(listOf("Mesa", "Órgano", "Televisor", "Zapatero"), o.map { it.nombre })
    }

    @Test fun elCsvPuedeDejarFueraLoSinRevisar() {
        val c = casa(Objeto(nombre = "Mesa"), Objeto(nombre = "Lámpara", confirmado = false))
        assertTrue("Lámpara" in Inventario.csv(c))
        assertFalse("Lámpara" in Inventario.csv(c, incluirSinRevisar = false))
        assertTrue("Mesa" in Inventario.csv(c, incluirSinRevisar = false))
    }

    @Test fun nombreDeArchivoSeguro() {
        assertEquals("inventario-casa-de-bogota-2026.csv", Inventario.nombreArchivo(Casa("Casa / de: Bogotá"), "csv", "2026"))
        assertEquals("inventario-casa-2026.md", Inventario.nombreArchivo(Casa("../.."), "md", "2026"))
    }

    @Test fun cambiarSoloTocaEsaHabitacion() {
        val c = Casa(habitaciones = listOf(Habitacion(id = "a", nombre = "A"), Habitacion(id = "b", nombre = "B")))
        assertEquals(listOf("A", "Nueva"), c.cambiar("b") { it.copy(nombre = "Nueva") }.habitaciones.map { it.nombre })
        assertEquals(c, c.cambiar("no-existe") { it.copy(nombre = "X") })
        assertNull(c.habitacion("no-existe"))
    }

    @Test fun sinUbicacionNoHayEstudioYElTextoLoAvisa() {
        val c = Casa("Casa", listOf(Habitacion(nombre = "Sala", aberturas = listOf(Abertura(azimut = 90.0)))))
        assertTrue(Inventario.soleamiento(c, bogota, 2026).isEmpty())
        assertTrue("Falta la ubicación" in Inventario.markdown(c, bogota, 2026))
        val ubicada = c.copy(latitud = 4.711, longitud = -74.072)
        assertEquals(1, Inventario.soleamiento(ubicada, bogota, 2026).size)
        assertTrue("## Soleamiento" in Inventario.markdown(ubicada, bogota, 2026))
    }

    @Test fun textoDeLosTramosDeSol() {
        val dia = java.time.LocalDate.of(2026, 6, 21)
        assertEquals("sin sol directo", Inventario.tramos(Sol.Dia(dia, emptyList())))
        val tramo = Sol.Tramo(java.time.LocalTime.of(6, 5), java.time.LocalTime.of(7, 35))
        assertEquals("6:05–7:35 (1,5 h)", Inventario.tramos(Sol.Dia(dia, listOf(tramo))))
    }

    @Test fun coordenadasFueraDeRangoNoSirven() {
        assertNull(Coordenadas.validas(91.0, 0.0))
        assertNull(Coordenadas.validas(0.0, 181.0))
        assertNull(Coordenadas.validas(0.0, 0.0))
        assertNull(Coordenadas.validas(null, 1.0))
        assertEquals(4.7 to -74.0, Coordenadas.validas(4.7, -74.0))
    }
}
