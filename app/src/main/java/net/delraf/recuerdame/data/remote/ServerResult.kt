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
            "No tienes conexión a Internet en este momento. Conéctate a Wi-Fi o datos móviles e intenta de nuevo."
        is ResourceDisabled ->
            message?.takeIf { it.isNotBlank() }
                ?: "Este servicio está pausado temporalmente. Intenta nuevamente más tarde."
        Forbidden ->
            "Este contenido no está disponible en este momento (Error 403). Intenta más tarde."
        NotFound ->
            "No pudimos encontrar la información solicitada en este momento (Error 404). Intenta más tarde."
        is ServerError ->
            "El servicio presenta inconvenientes temporales (Error $code). Por favor, intenta en unos minutos."
        Timeout ->
            "La conexión tardó más de lo esperado. Verifica tu señal e intenta nuevamente."
        is InvalidResponse ->
            "Recibimos una respuesta inesperada del servicio. Intenta nuevamente más tarde."
        is UnexpectedError ->
            "No pudimos completar la consulta en este momento. Intenta de nuevo más tarde."
    }
}
