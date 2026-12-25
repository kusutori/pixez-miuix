package com.perol.pixez.shared.platform

import okio.Path

expect fun errorLogDirectory(): String?

expect fun downloadCompletionJournalDirectory(): Path?

expect fun installErrorLogAntilog()
