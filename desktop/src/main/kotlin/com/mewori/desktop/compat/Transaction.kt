@file:Suppress("PackageDirectoryMismatch")

package androidx.room

/** Same name and behaviour as room-ktx's Android-only helper. */
suspend fun <R> RoomDatabase.withTransaction(block: suspend () -> R): R =
    useWriterConnection { connection -> connection.immediateTransaction { block() } }
