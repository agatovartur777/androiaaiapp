package com.example.aichat.data.remote

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

/**
 * Line reader for an SSE / NDJSON byte stream.
 *
 * Bytes are decoded as UTF-8 by InputStreamReader, which keeps a partial multi-byte
 * sequence until the rest of it arrives. So an emoji or a Cyrillic letter cut in the
 * middle by the network is never turned into a broken character.
 * Lines are split on \n, \r\n or \r. An empty line ends an SSE event (see [SseAccumulator]).
 */
fun sseReader(input: InputStream): BufferedReader =
    BufferedReader(InputStreamReader(input, StandardCharsets.UTF_8))
