package com.rescatapp.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cifra y descifra credenciales sensibles en reposo usando una clave AES-GCM
 * almacenada en AndroidKeyStore.
 */
@Singleton
class CifradorCredencialesKeystore @Inject constructor() {

    fun cifrar(textoPlano: String): String {
        if (textoPlano.isEmpty()) return ""
        return runCatching {
            val clave = obtenerOCrearClave()
            val cifrador = Cipher.getInstance(TRANSFORMACION)
            cifrador.init(Cipher.ENCRYPT_MODE, clave)
            val iv = cifrador.iv
            val cifrado = cifrador.doFinal(textoPlano.toByteArray(Charsets.UTF_8))
            val combinado = ByteArray(iv.size + cifrado.size)
            System.arraycopy(iv, 0, combinado, 0, iv.size)
            System.arraycopy(cifrado, 0, combinado, iv.size, cifrado.size)
            PREFIJO_CIFRADO + Base64.encodeToString(combinado, Base64.NO_WRAP)
        }.getOrDefault(textoPlano)
    }

    fun descifrar(valorAlmacenado: String): String {
        if (!valorAlmacenado.startsWith(PREFIJO_CIFRADO)) return valorAlmacenado
        return runCatching {
            val codificado = valorAlmacenado.removePrefix(PREFIJO_CIFRADO)
            val datos = Base64.decode(codificado, Base64.NO_WRAP)
            val iv = datos.copyOfRange(0, TAMANO_IV_BYTES)
            val cifrado = datos.copyOfRange(TAMANO_IV_BYTES, datos.size)
            val clave = obtenerOCrearClave()
            val cifrador = Cipher.getInstance(TRANSFORMACION)
            cifrador.init(Cipher.DECRYPT_MODE, clave, GCMParameterSpec(TAMANO_TAG_BITS, iv))
            String(cifrador.doFinal(cifrado), Charsets.UTF_8)
        }.getOrDefault("")
    }

    private fun obtenerOCrearClave(): SecretKey {
        val keyStore = KeyStore.getInstance(PROVEEDOR_KEYSTORE).apply { load(null) }
        val existente = keyStore.getKey(ALIAS_CLAVE, null) as? SecretKey
        if (existente != null) return existente

        val generador = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            PROVEEDOR_KEYSTORE
        )
        val especificacion = KeyGenParameterSpec.Builder(
            ALIAS_CLAVE,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generador.init(especificacion)
        return generador.generateKey()
    }

    private companion object {
        const val PROVEEDOR_KEYSTORE = "AndroidKeyStore"
        const val ALIAS_CLAVE = "rescatapp_sesion_aes_gcm"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
        const val PREFIJO_CIFRADO = "enc_v1:"
        const val TAMANO_IV_BYTES = 12
        const val TAMANO_TAG_BITS = 128
    }
}
