package com.appibrium.ipcallbd.core

data class Contact(
    val name: String,
    val number: String,
    val favorite: Boolean = false,
) {
    val initials: String
        get() = name.trim().split(" ").filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "#" }
}
