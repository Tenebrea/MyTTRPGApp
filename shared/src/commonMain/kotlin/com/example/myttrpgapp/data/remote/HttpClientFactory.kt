package com.example.myttrpgapp.data.remote

import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json

/** Platform engine is supplied by each target; everything else about the client is shared. */
expect fun createHttpClient(json: Json): HttpClient
