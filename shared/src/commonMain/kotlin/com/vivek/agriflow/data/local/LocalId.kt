package com.vivek.agriflow.data.local

import kotlin.random.Random
import kotlinx.datetime.Clock

fun generateLocalId(prefix: String): String =
    "$prefix-${Clock.System.now().toEpochMilliseconds()}-${Random.nextInt(100_000, 999_999)}"
