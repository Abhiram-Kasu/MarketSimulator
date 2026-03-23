package org.abhiramkasu.ui

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform