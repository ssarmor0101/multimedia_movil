// Fichero de compilación de nivel superior (raíz del proyecto).
// Aquí solo se DECLARAN los plugins con su versión (tomada del catálogo libs.versions.toml);
// `apply false` indica que no se aplican a la raíz, sino a cada módulo que los necesite (app).
plugins {
    alias(libs.plugins.android.application) apply false
    // Nota: con AGP 9 ya no hace falta el plugin "org.jetbrains.kotlin.android":
    // AGP compila Kotlin por sí mismo ("built-in Kotlin").
    alias(libs.plugins.kotlin.compose) apply false
}
