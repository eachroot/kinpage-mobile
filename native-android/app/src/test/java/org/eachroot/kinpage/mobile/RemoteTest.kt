package org.eachroot.kinpage.mobile

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteTest {
    private val desktopId = "e33d3cf0-549d-4e87-b162-05bb53a06b25"
    private val siteId = "2cfe81d0-0e72-48b0-9558-1968e1f17bdd"
    private val draftId = "17775cdf-6f78-4e70-a8f8-0f8e78c77de1"
    private val operationId = "aa2423e6-b8c8-4b9e-a49c-e07dd478c458"
    private val taskId = "cb99fede-9c84-4afa-bbf4-fbc196b971c1"
    private val relay = "https://remote.example"
    private val host = "a".repeat(64)
    private val code = "b".repeat(64)
    private val token = "c".repeat(64)
    private val pairLink = "kinlink://pair?v=1&relay=https%3A%2F%2Fremote.example&host=$host&code=$code"
    private val connection = DesktopConnection.Relay(relay, host, desktopId, "Desktop", token)

    @Test
    fun pairingRejectsAmbiguousOrUntrustedLinks() {
        val parsed = pairingOffer(pairLink)
        assertEquals("$relay/remote/v1/desktops/$host", parsed.identity)
        assertEquals(code, parsed.code)
        assertEquals(parsed, pairingOffer(pairLink.replace("kinlink", "kinpage")))
        for (invalid in listOf(
            pairLink.replace("kinlink", "other"), pairLink.replace("://pair?", "://connect?"),
            "$pairLink&code=$code", "$pairLink#fragment",
            pairLink.replace("https%3A", "http%3A"),
            pairLink.replace("remote.example", "other%40remote.example"),
            pairLink.replace("remote.example", "remote.example%2Froute"),
            pairLink.replace("v=1", "v=2"), pairLink.replace("v=1", "v=%Q0"),
        )) for (scheme in listOf("kinlink", "kinpage")) {
            assertEquals(Issue.PairLink, assertThrows(KinPageError::class.java) {
                pairingOffer(invalid.replace("kinlink", scheme))
            }.issue)
        }
    }

    @Test
    fun pairingUsesTheOriginInTheKinLinkOffer() {
        val offer = pairingOffer(pairLink.replace("remote.example", "remote.ethna.me"))
        val pending = PendingPair(offer, token, "Phone")
        assertTrue(pending.matches("https://remote.ethna.me/remote/v1/desktops/$host"))
        assertFalse(pending.matches(connection.identity))
        val client = DesktopClient { url, headers, body, _ ->
            assertEquals("https://remote.ethna.me/remote/v1/desktops/$host/pair", url)
            assertEquals("Bearer $token", headers["Authorization"])
            val request = JSONObject(body!!)
            assertEquals(code, request.getString("code"))
            assertEquals("Phone", request.getString("name"))
            HttpReply(200, JSONObject().put("hostId", host).put("desktopId", desktopId)
                .put("name", "Desktop").toString())
        }
        assertEquals(offer.identity, client.pair(offer, pending.token, pending.name).identity)
    }

    @Test
    fun bothTransportsUseTheKinLinkDesktopHeader() {
        val direct = directConnection("https://desktop.example", "writer", "example")
        for (desktop in listOf(connection, direct)) {
            val client = DesktopClient { url, headers, _, _ ->
                assertEquals("${desktop.mobileRoot}publish-tasks?limit=50", url)
                assertEquals(desktopId, headers["X-KinLink-Desktop-Id"])
                assertEquals(desktopId, headers["X-Kinpage-Desktop-Id"])
                assertEquals(2, headers.keys.count { it.endsWith("-Desktop-Id", ignoreCase = true) })
                HttpReply(200, """{"tasks":[]}""")
            }
            assertTrue(client.tasks(desktop, desktopId).isEmpty())
        }
    }

    @Test
    fun lostPublicationReceiptReusesTargetOperationAndPhoto() {
        val local = Publication(draftId, connection.identity, desktopId, siteId, "Journal", " Field notes ",
            operationId, 9, null, null, "Body\n", "YXNk")
        val submitBodies = mutableListOf<String>()
        val client = DesktopClient { url, headers, body, _ ->
            assertEquals("${connection.mobileRoot}publish-tasks", url)
            assertEquals("Bearer $token", headers["Authorization"])
            assertEquals(desktopId, headers["X-KinLink-Desktop-Id"])
            assertEquals(desktopId, headers["X-Kinpage-Desktop-Id"])
            assertEquals(operationId, headers["Idempotency-Key"])
            submitBodies.add(body!!)
            if (submitBodies.size == 1) HttpReply(504, "") else HttpReply(200, sampleTask().toString())
        }
        assertEquals(Issue.Timeout, assertThrows(KinPageError::class.java) {
            client.submit(connection, local)
        }.issue)
        assertEquals(taskId, client.submit(connection, local).id)
        assertEquals(submitBodies.first(), submitBodies.last())
        val sent = JSONObject(submitBodies.last())
        assertEquals(draftId, sent.getString("articleId"))
        assertEquals(siteId, sent.getString("siteId"))
        assertEquals("Field notes", sent.getString("title"))
        assertEquals("Body\n", sent.getJSONObject("content").getString("markdown"))
        assertEquals("YXNk", sent.getJSONObject("content").getString("jpeg"))
    }

    @Test
    fun workspaceAndTaskResponsesArePinnedToDesktop() {
        val wrong = "adf8887b-601d-4e0f-b2a0-115dfa85e935"
        val wrongWorkspace = Workspace(wrong, emptyList(), true).toJson()
        val client = DesktopClient { _, _, _, _ -> HttpReply(200, wrongWorkspace.toString()) }
        assertEquals(Issue.WrongDesktop, assertThrows(KinPageError::class.java) { client.workspace(connection) }.issue)
        assertEquals(Issue.WrongDesktop, assertThrows(KinPageError::class.java) { parseTask(sampleTask(), wrong) }.issue)
    }

    @Test
    fun hostingIsShownForTheVerifiedVersionAndOnlyHttpsCanBeOpened() {
        val cid = "bafybeihdwdcefgh4dqkjv67uzcmw7ojee6xedzdetojuzjevtenxquvyku"
        val result = JSONObject().put("articleUrl", "http://remote.example/blog").put("cid", cid)
            .put("hosted", JSONObject().put("cid", "other").put("verifiedAt", 23))
        val data = sampleTask().put("status", "completed").put("result", result)
        val older = parseTask(data, desktopId)
        assertFalse(older.hosted)
        assertNull(older.articleUrl)
        result.getJSONObject("hosted").put("cid", cid).put("verifiedAt", 0)
        assertFalse(parseTask(data, desktopId).hosted)
        result.getJSONObject("hosted").put("verifiedAt", 23)
        assertFalse(parseTask(data.put("status", "verifying"), desktopId).hosted)
        data.put("status", "completed")
        result.put("articleUrl", "https://remote.example/blog/")
        val verified = parseTask(data, desktopId)
        assertTrue(verified.hosted)
        assertEquals("https://remote.example/blog/", verified.articleUrl)
    }

    private fun sampleTask() = JSONObject().put("taskId", taskId).put("desktopId", desktopId)
        .put("siteId", siteId).put("articleId", draftId).put("title", "Field notes")
        .put("siteName", "Journal").put("source", "mobile").put("status", "accepted")
        .put("version", 1).put("updatedAt", 23)
}
