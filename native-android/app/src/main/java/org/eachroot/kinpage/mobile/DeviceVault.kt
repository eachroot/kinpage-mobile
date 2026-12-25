package org.eachroot.kinpage.mobile

import android.content.Context
import androidx.compose.runtime.Immutable
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Immutable
internal data class PendingPair(val offer: PairingOffer, val token: String, val name: String) {
    fun matches(target: String) = offer.identity == target
}

@Immutable
internal data class Devices(
    val list: List<DesktopConnection>, val activeIdentity: String?, val pending: PendingPair? = null,
) {
    val active get() = list.find { it.identity == activeIdentity }
}

internal class DeviceVault(context: Context) {
    private val prefs = context.getSharedPreferences("kinlink_devices", Context.MODE_PRIVATE)
    private val alias = "${context.packageName}.kinlink.devices"
    private val keyStore by lazy { KeyStore.getInstance(keyStoreProvider).apply { load(null) } }
    private var current: Devices? = null

    @Synchronized
    fun devices(): Devices {
        current?.let { return it }
        val sealed = prefs.getString("devices", null)
        val devices = if (sealed == null) {
            Devices(emptyList(), null)
        } else {
            val json = jsonObject(open(jsonObject(sealed), secret(create = false)))
            val pending = json.optJSONObject("pending")?.let(::decodePending)
            val connections = json.optJSONArray("devices")?.objects()?.map(::decodeConnection).orEmpty()
            Devices(connections, json.string("active"), pending)
        }
        current = devices
        return devices
    }

    @Synchronized
    fun savePairing(offer: PairingOffer, name: String): PendingPair {
        val devices = devices()
        val token = devices.pending?.takeIf { it.matches(offer.identity) }?.token ?: deviceToken()
        return PendingPair(offer, token, validDeviceName(name)).also {
            save(devices.copy(pending = it))
        }
    }

    @Synchronized
    fun add(connection: DesktopConnection) {
        val devices = devices()
        save(devices.copy(
            list = listOf(connection) + devices.list.filterNot { it.identity == connection.identity },
            activeIdentity = connection.identity,
            pending = devices.pending?.takeUnless { it.matches(connection.identity) },
        ))
    }

    @Synchronized
    fun select(identity: String) {
        val devices = devices()
        if (devices.list.none { it.identity == identity }) throw KinPageError(Issue.WrongDesktop)
        save(devices.copy(activeIdentity = identity))
    }

    @Synchronized
    fun forget(identity: String) {
        val devices = devices()
        save(devices.copy(
            list = devices.list.filterNot { it.identity == identity },
            activeIdentity = devices.activeIdentity?.takeUnless { it == identity },
        ))
    }

    private fun save(devices: Devices) {
        val json = JSONObject()
            .put("devices", JSONArray(devices.list.map(::encodeConnection)))
            .put("active", devices.activeIdentity)
            .put("pending", devices.pending?.let(::encodePending))
        val cipher = Cipher.getInstance(cipherName).apply { init(Cipher.ENCRYPT_MODE, secret(create = true)) }
        val sealed = JSONObject().put("iv", encode(cipher.iv)).put("tlen", 128)
            .put("ct", encode(cipher.doFinal(json.toString().toByteArray())))
        if (!prefs.edit().putString("devices", sealed.toString()).commit()) throw KinPageError(Issue.Storage)
        current = devices
    }

    private fun secret(create: Boolean): SecretKey {
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        if (!create) throw KinPageError(Issue.Storage)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, keyStoreProvider).run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            generateKey()
        }
    }

    private fun open(sealed: JSONObject, key: SecretKey): String {
        val cipher = Cipher.getInstance(cipherName)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(
            sealed.getInt("tlen"), Base64.decode(sealed.getString("iv"), Base64.DEFAULT),
        ))
        return cipher.doFinal(Base64.decode(sealed.getString("ct"), Base64.DEFAULT)).toString(Charsets.UTF_8)
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private companion object {
        const val keyStoreProvider = "AndroidKeyStore"
        const val cipherName = "AES/GCM/NoPadding"
    }
}

private fun encodeConnection(connection: DesktopConnection) = when (connection) {
    is DesktopConnection.Relay -> JSONObject().put("origin", connection.origin).put("relayHost", connection.host)
        .put("desktopId", connection.desktopId).put("name", connection.name).put("token", connection.token)
    is DesktopConnection.Direct -> JSONObject().put("origin", connection.origin)
        .put("username", connection.username).put("password", connection.password)
}

private fun decodeConnection(json: JSONObject): DesktopConnection {
    val host = json.string("relayHost")
    val origin = json.string("origin").orEmpty()
    return if (host != null) relayConnection(
        origin, host, json.string("desktopId"), json.string("name").orEmpty(), json.string("token").orEmpty(),
    ) else directConnection(origin, json.string("username").orEmpty(), json.string("password").orEmpty())
}

private fun encodePending(pending: PendingPair) = JSONObject()
    .put("token", pending.token).put("name", pending.name)
    .put("origin", pending.offer.origin).put("host", pending.offer.host).put("code", pending.offer.code)

private fun decodePending(json: JSONObject) = PendingPair(
    PairingOffer(json.getString("origin"), json.getString("host"), json.getString("code")),
    json.getString("token"), json.getString("name"),
)
