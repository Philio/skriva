package dev.skriva.core

@RequiresOptIn(message = "Skriva's own modules share this. Apps use SkrivaEditor or SkrivaViewer.", level = RequiresOptIn.Level.ERROR)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
annotation class SkrivaInternalApi
