package net.delraf.recuerdame.data.remote

/**
 * Resultado tipado para operaciones de red contra delraf.net,
 * diferenciando explícitamente errores de conectividad, disponibilidad y HTTP.
 */
sealed class ServerResult<out T> {
    data class Success<T>(val data: T) : ServerResult<T>()
    data object NoInternet : ServerResult<Nothing>()
    data class ResourceDisabled(val message: String? = null) : ServerResult<Nothing>()
    data object Forbidden : ServerResult<Nothing>()
    data object NotFound : ServerResult<Nothing>()
    data class ServerError(val code: Int) : ServerResult<Nothing>()
    data object Timeout : ServerResult<Nothing>()
    data class InvalidResponse(val detail: String) : ServerResult<Nothing>()
    data class UnexpectedError(val detail: String) : ServerResult<Nothing>()

    fun toUserMessage(): String = when (this) {
        is Success -> ""
        NoInternet ->
            "Sin conexión a Internet. Verifica tu red Wi-Fi o datos móviles e intenta nuevamente."
        is ResourceDisabled ->
            message?.takeIf { it.isNotBlank() }
                ?: "Este recurso no está habilitado temporalmente en el servidor."
        Forbidden ->
            "Acceso denegado (Error 403). El recurso en delraf.net no tiene permisos públicos habilitados."
        NotFound ->
            "Recurso no encontrado en el servidor (Error 404). Verifica que los archivos estén publicados en delraf.net."
        is ServerError ->
            "El servidor delraf.net presentó un error interno (Error $code). Intenta más tarde."
        Timeout ->
            "Tiempo de espera agotado al conectar con delraf.net. Intenta nuevamente."
        is InvalidResponse ->
            "La respuesta del servidor tiene un formato inválido ($detail)."
        is UnexpectedError ->
            "Ocurrió un error inesperado al consultar el servidor ($detail)."
    }
}
