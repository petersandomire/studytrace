package com.cs407.studytrace.Helpers.IcalHelpers

private const val LF: Byte = 10
private const val CR: Byte = 13
private fun Byte.isSpaceOrTab() = this == 32.toByte() || this == 9.toByte()

