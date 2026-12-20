package com.nad.riyadalsalheen.model

// Typed numbers need no converting back: toIntOrNull reads ٠–٩ too.
fun Int.arabic(): String = toString().map { if (it in '0'..'9') '٠' + (it - '0') else it }.joinToString("")
