package com.vivek.agriflow

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform