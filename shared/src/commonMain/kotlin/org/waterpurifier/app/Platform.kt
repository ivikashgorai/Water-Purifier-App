package org.waterpurifier.app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform