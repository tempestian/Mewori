@file:Suppress("PackageDirectoryMismatch")

package android.content

abstract class Context {
    abstract val filesDir: java.io.File
    abstract fun getString(resId: Int): String
}
