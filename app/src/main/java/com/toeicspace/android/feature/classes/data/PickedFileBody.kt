package com.toeicspace.android.feature.classes.data

import com.toeicspace.android.feature.classes.domain.PickedFile
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okio.Buffer
import okio.BufferedSink
import okio.source

private const val CHUNK_BYTES = 64L * 1024
private const val PERCENT = 100

/** Streams the picked file, so its size does not matter to memory; can be sent again on a 401. */
internal class PickedFileBody(
    private val file: PickedFile,
    private val reader: AssignmentFileReader,
    private val mimeType: String = "application/octet-stream",
    private val onProgress: (Float) -> Unit,
) : RequestBody() {
    override fun contentType(): MediaType = mimeType.toMediaType()

    override fun contentLength(): Long = file.sizeBytes

    override fun writeTo(sink: BufferedSink) {
        reader.open(file.uri).source().use { source ->
            val chunk = Buffer()
            var sent = 0L
            var reported = -1L
            var read = source.read(chunk, CHUNK_BYTES)
            while (read != -1L) {
                sink.write(chunk, read)
                sent += read
                val percent = sent * PERCENT / file.sizeBytes
                if (percent != reported) {
                    reported = percent
                    onProgress(percent / PERCENT.toFloat())
                }
                read = source.read(chunk, CHUNK_BYTES)
            }
        }
    }
}
