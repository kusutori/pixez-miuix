package com.perol.pixez.shared.data.repository

import okio.Path.Companion.toPath
import java.io.File

/** Compatibility overload for Android/JVM tests constructing [DownloadCompletionJournal] with [File]. */
internal fun DownloadCompletionJournal(directory: File?): DownloadCompletionJournal =
    DownloadCompletionJournal(directory?.absolutePath?.toPath())
