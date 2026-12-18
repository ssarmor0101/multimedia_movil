package com.alanturing.camerax_tflite.viewmodel

import kotlin.math.min
import kotlin.math.roundToInt

/** Región cuadrada de una imagen: esquina superior izquierda y longitud del lado, en píxeles. */
data class Recorte(val izquierda: Int, val arriba: Int, val lado: Int)

/**
 * Calcula el mayor recorte cuadrado posible de una imagen de [ancho] x [alto] píxeles,
 * centrado lo más cerca posible del punto ([xRelativa], [yRelativa]).
 *
 * Las coordenadas del punto son relativas (de 0 a 1) y no en píxeles: 0.5 es el centro de la
 * imagen. Así el mismo punto sirve para imágenes de distinta resolución, como la de la
 * previsualización y la de la foto capturada.
 *
 * Se trata de una función "pura" (su resultado depende solo de sus parámetros y no usa
 * clases de Android), lo que permite probarla con un test unitario normal (ver RecorteTest).
 */
fun calcularRecorteCuadrado(ancho: Int, alto: Int, xRelativa: Float, yRelativa: Float): Recorte {
    // El cuadrado más grande que cabe tiene como lado la dimensión más corta de la imagen
    val lado = min(ancho, alto)
    // Centramos el cuadrado en el punto y, con coerceIn, evitamos que se salga de la imagen
    val izquierda = (xRelativa * ancho - lado / 2f).roundToInt().coerceIn(0, ancho - lado)
    val arriba = (yRelativa * alto - lado / 2f).roundToInt().coerceIn(0, alto - lado)
    return Recorte(izquierda, arriba, lado)
}
