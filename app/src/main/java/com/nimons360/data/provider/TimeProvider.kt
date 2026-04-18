package com.nimons360.data.provider

import java.time.Instant

class TimeProvider {
    fun nowIsoUtc(): String = Instant.now().toString()
}