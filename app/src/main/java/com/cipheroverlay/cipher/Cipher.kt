package com.cipheroverlay.cipher
interface Cipher {
    val tag: String
    fun encode(plain: String): String
    fun decode(payload: String): Result<String>
}
