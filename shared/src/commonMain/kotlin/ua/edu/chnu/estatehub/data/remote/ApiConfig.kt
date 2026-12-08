package ua.edu.chnu.estatehub.data.remote

object ApiConfig {
    const val BASE_URL = "https://dummyjson.com/"

    /** Короткий термін життя access-токена, щоб автооновлення було видно під час захисту. */
    const val ACCESS_TOKEN_TTL_MINUTES = 2
}
