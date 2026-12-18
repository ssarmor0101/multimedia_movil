package com.alanturing.camerax_tflite.viewmodel

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pruebas unitarias de [calcularRecorteCuadrado]. Se ejecutan en el ordenador (JVM), sin
 * emulador, porque la función no depende de clases de Android.
 * Para lanzarlas: botón ▶ junto a la clase o `gradlew test`.
 */
class RecorteTest {

    @Test
    fun imagenApaisada_puntoCentral_recorteCentrado() {
        // Imagen de 400x300: el lado del cuadrado es 300 y sobra 100 en horizontal
        val recorte = calcularRecorteCuadrado(400, 300, 0.5f, 0.5f)
        assertEquals(Recorte(izquierda = 50, arriba = 0, lado = 300), recorte)
    }

    @Test
    fun imagenVertical_puntoEnElBorde_noSeSaleDeLaImagen() {
        // Tocando muy arriba, el recorte se "pega" al borde superior en vez de salirse
        val recorte = calcularRecorteCuadrado(300, 400, 0.5f, 0.0f)
        assertEquals(Recorte(izquierda = 0, arriba = 0, lado = 300), recorte)
    }

    @Test
    fun imagenVertical_puntoAbajo_recortePegadoAlBordeInferior() {
        val recorte = calcularRecorteCuadrado(300, 400, 0.5f, 1.0f)
        assertEquals(Recorte(izquierda = 0, arriba = 100, lado = 300), recorte)
    }

    @Test
    fun imagenCuadrada_recorteEsLaImagenCompleta() {
        val recorte = calcularRecorteCuadrado(300, 300, 0.2f, 0.8f)
        assertEquals(Recorte(izquierda = 0, arriba = 0, lado = 300), recorte)
    }
}
