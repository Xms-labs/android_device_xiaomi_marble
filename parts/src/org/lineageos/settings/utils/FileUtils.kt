/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.settings.utils

import android.util.Log
import java.io.File

object FileUtils {
    private const val TAG = "FileUtils"

    fun readOneLine(fileName: String): String? =
        runCatching { File(fileName).bufferedReader().use { it.readLine() } }
            .onFailure { Log.e(TAG, "Could not read from file $fileName", it) }
            .getOrNull()

    fun readLineInt(fileName: String): Int =
        readOneLine(fileName)?.trim()?.toIntOrNull() ?: 0

    fun writeLine(fileName: String, value: String): Boolean =
        runCatching {
            File(fileName).bufferedWriter().use { it.write(value) }
            true
        }.onFailure {
            Log.e(TAG, "Could not write to file $fileName", it)
        }.getOrDefault(false)

    fun fileExists(fileName: String): Boolean = File(fileName).exists()

    fun isFileReadable(fileName: String): Boolean = File(fileName).let { it.exists() && it.canRead() }

    fun isFileWritable(fileName: String): Boolean = File(fileName).let { it.exists() && it.canWrite() }

    fun delete(fileName: String): Boolean =
        runCatching { File(fileName).delete() }.getOrDefault(false)

    fun rename(srcPath: String, dstPath: String): Boolean =
        runCatching { File(srcPath).renameTo(File(dstPath)) }.getOrDefault(false)
}
