package org.eachroot.kinpage.mobile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeNotNull
import org.junit.Test
import java.io.File
import java.net.URI
import java.security.KeyStore
import java.security.cert.CertificateFactory
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory

// Invoked by the Windows checkout's TestMobileClientSharedPublishIntegration.
// Trust only that test server's certificate in this test worker. The production
// transport still performs normal hostname and certificate checks.
class DesktopIntegrationTest {
    @Test
    fun recoverAfterLostReceipt() {
        val phase = System.getenv("KINPAGE_TEST_PHASE")
        assumeNotNull(phase)
        require(phase in setOf("drop", "replay", "complete"))
        val dir = File(requireNotNull(System.getenv("KINPAGE_TEST_DIR")))
        val origin = requireNotNull(System.getenv("KINPAGE_TEST_ORIGIN"))
        require(URI(origin).host == "127.0.0.1")
        val cert = File(dir, "test-ca.pem").inputStream().use {
            CertificateFactory.getInstance("X.509").generateCertificate(it)
        }
        val trust = KeyStore.getInstance(KeyStore.getDefaultType()).apply {
            load(null, null)
            setCertificateEntry("desktop", cert)
        }
        val manager = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply { init(trust) }
        val tls = SSLContext.getInstance("TLS").apply { init(null, manager.trustManagers, null) }
        val previous = HttpsURLConnection.getDefaultSSLSocketFactory()
        try {
            HttpsURLConnection.setDefaultSSLSocketFactory(tls.socketFactory)
            val desktop = directConnection(origin, "Planet", "test-passcode")
            val client = DesktopClient()
            val workspace = client.workspace(desktop)
            assertTrue(workspace.supportsArticles)
            val daily = requireNotNull(workspace.daily)
            val stats = requireNotNull(workspace.writingStats)
            assertEquals(daily.date, stats.today.toString())
            assertEquals(BadgeId.entries.toList(), stats.badges.map { it.id })
            assertEquals(if (phase == "drop") 0 else 1, stats.publishedCount)
            assertEquals(if (phase == "drop") 0L else 22L, stats.totalChars)
            val published = stats.badges.single { it.id == BadgeId.Published }
            assertEquals(phase != "drop", published.unlocked)
            assertEquals(if (phase == "drop") 0f else 0.2f, published.progress, 0.00001f)
            assertEquals(stats, parseWorkspace(workspace.toJson()).writingStats)
            java.time.LocalDate.parse(daily.date)
            assertTrue(daily.calendarText.isNotBlank() && daily.quote.isNotBlank())
            val day = daily.date.substring(5).let { if (it == "02-29") "02-28" else it }
            assertEquals(6, daily.images.size)
            assertEquals(6, daily.images.distinct().size)
            assertTrue(daily.images.all { it.startsWith("https://daily.eachroot.com/v1/") && it.endsWith("/$day.webp") })
            assertEquals(daily.images[3], daily.imageUrl)
            assertEquals(daily.images[4], daily.nextImage(daily.imageUrl))
            assertEquals(daily, parseWorkspace(workspace.toJson()).daily)
            val site = workspace.sites.single { it.id == uuid(System.getenv("KINPAGE_TEST_SITE")) }
            assertTrue(site.canPublish)
            val publication = Publication(
                draftId = "ef62d160-8da1-41fb-b397-8b19c246086d",
                identity = desktop.identity, desktopId = workspace.desktopId,
                siteId = site.id, siteName = site.name, title = "Field notes",
                operationId = "f6e595ad-286c-48f6-a1d9-1e8ec0d3c9d3", updatedAt = 1,
                task = null, blocked = null, content = "Original confirmed body.\n", photo = null,
            )
            val mobileID = uuid(System.getenv("KINPAGE_TEST_TASK"))
            when (phase) {
                "drop" -> {
                    val error = runCatching { client.submit(desktop, publication) }.exceptionOrNull()
                    assertEquals(Issue.Offline, (error as? KinPageError)?.issue)
                }
                "replay" -> {
                    val receipt = client.submit(desktop, publication)
                    assertEquals(mobileID, receipt.id)
                    assertEquals(TaskStatus.publishing, client.task(desktop, workspace.desktopId, receipt.id).status)
                }
                "complete" -> {
                    val desktopID = requireNotNull(uuid(System.getenv("KINPAGE_TEST_DESKTOP_TASK")))
                    val tasks = client.tasks(desktop, workspace.desktopId)
                    assertEquals(2, tasks.size)
                    assertEquals("mobile", tasks.single { it.id == mobileID }.source)
                    assertEquals("desktop", tasks.single { it.id == desktopID }.source)
                    assertTrue(tasks.all { it.status == TaskStatus.completed })
                }
            }
            check(File(dir, "$phase.ok").createNewFile())
        } finally {
            HttpsURLConnection.setDefaultSSLSocketFactory(previous)
        }
    }
}
