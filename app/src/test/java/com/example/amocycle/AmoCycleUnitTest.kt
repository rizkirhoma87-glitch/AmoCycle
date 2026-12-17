package com.example.amocycle

import com.example.amocycle.data.local.TokenManager
import com.example.amocycle.data.remote.ApiService
import com.example.amocycle.data.repository.AmoCycleRepository
import com.example.amocycle.data.repository.ApiResult
import com.example.amocycle.utils.FormatUtils
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AmoCycleUnitTest {

    private lateinit var server: MockWebServer
    private lateinit var apiService: ApiService

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        apiService = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun formatUtils_resolvesDisplayNameAndRejectsSha256Hash() {
        val sha256Hash = "d672e63a542eba8bc1044b18be4a244ebf478fdc788c6afb744d6a2b926ca853"
        assertEquals("Rizki Rhoma", FormatUtils.resolveDisplayName("Rizki Rhoma", "rizkirhoma5@gmail.com"))
        assertEquals("Rizki", FormatUtils.resolveDisplayName(sha256Hash, "rizki.rhoma@gmail.com"))
        assertEquals("Rizkirhoma5", FormatUtils.resolveDisplayName("", "rizkirhoma5@gmail.com"))
        assertEquals("R", FormatUtils.avatarInitial("Rizki Rhoma"))
    }

    @Test
    fun formatUtils_mapsStatusesAndMetricsAccurately() {
        assertEquals("Aman", FormatUtils.statusLabel("normal"))
        assertEquals("Waspada", FormatUtils.statusLabel("warning"))
        assertEquals("Bahaya", FormatUtils.statusLabel("danger"))
        assertEquals("Menunggu", FormatUtils.treatmentStatusLabel("menunggu"))
        assertEquals("Diproses", FormatUtils.treatmentStatusLabel("diproses"))
        assertEquals("Selesai", FormatUtils.treatmentStatusLabel("selesai"))
        assertEquals("600 ekor/m\u00B2", FormatUtils.formatStockingDensity(60000, 100.0))
        assertNotNull(FormatUtils.parseIsoDate("2026-12-16T14:15:00.000000Z"))
    }

    @Test
    fun apiService_parsesLaravelDecimalStringsAndRealtimeResponse() = runTest {
        val json = """
            {
              "pond": {
                "id": 1,
                "name": "Kolam A1",
                "area_m2": "150.00",
                "seed_count": 10000,
                "status": "danger"
              },
              "reading": {
                "id": 42,
                "pond_id": 1,
                "tan": "3.500",
                "nh3": "0.6215",
                "ph": "8.40",
                "temperature": "31.00",
                "recorded_at": "2026-12-16T14:15:00.000000Z"
              },
              "active_alert": {
                "id": 7,
                "pond_id": 1,
                "reading_id": 42,
                "level": "danger",
                "message": "Amonia kolam Kolam A1 tinggi! Segera lakukan penanganan.",
                "status": "active",
                "resolved_at": null,
                "created_at": "2026-12-16T14:15:00.000000Z"
              },
              "thresholds": {
                "nh3": { "id": 1, "parameter": "nh3", "warning_at": "0.0200", "danger_at": "0.0500" },
                "tan": { "id": 2, "parameter": "tan", "warning_at": "1.0000", "danger_at": "3.0000" }
              }
            }
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(json))
        val res = apiService.getPondRealtime(1L)

        assertTrue(res.isSuccessful)
        val body = res.body()!!
        assertEquals("Kolam A1", body.pond.name)
        assertEquals(150.0, body.pond.areaM2, 0.001)
        assertEquals(0.6215, body.reading!!.nh3, 0.0001)
        assertEquals(0.05, body.thresholds["nh3"]!!.dangerAt, 0.0001)
        assertEquals(7L, body.activeAlert!!.id)
    }

    @Test
    fun apiService_parsesPondsListWithLatestReading() = runTest {
        val json = """
            [
              {
                "id": 5,
                "user_id": 2,
                "name": "Kolam Uji",
                "area_m2": "200.00",
                "seed_count": 12000,
                "status": "warning",
                "nh3_warning_at": 0.02,
                "nh3_danger_at": 0.05,
                "latest_reading": {
                  "id": 9,
                  "pond_id": 5,
                  "tan": "1.000",
                  "nh3": "0.0271",
                  "ph": "7.60",
                  "temperature": "28.00",
                  "recorded_at": "2026-12-16T14:15:00.000000Z"
                }
              }
            ]
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setBody(json))
        val res = apiService.getPonds()

        assertTrue(res.isSuccessful)
        val ponds = res.body()!!
        assertEquals(1, ponds.size)
        assertEquals(0.0271, ponds[0].latestReading!!.nh3, 0.0001)
        assertEquals(0.05, ponds[0].nh3DangerAt!!, 0.0001)
    }

    @Test
    fun tokenManager_normalizesTunnelAndLanUrls() {
        assertEquals(
            "https://modification-explicitly-responses-project.trycloudflare.com/api/",
            TokenManager.normalizeBaseUrl("modification-explicitly-responses-project.trycloudflare.com")
        )
        assertEquals(
            "https://modification-explicitly-responses-project.trycloudflare.com/api/",
            TokenManager.normalizeBaseUrl("http://modification-explicitly-responses-project.trycloudflare.com/up")
        )
        assertEquals(
            "https://modification-explicitly-responses-project.trycloudflare.com/api/",
            TokenManager.normalizeBaseUrl("https://modification-explicitly-responses-project.trycloudflare.com/api/\n")
        )
        assertEquals(
            "http://192.168.1.10:8000/api/",
            TokenManager.normalizeBaseUrl("192.168.1.10:8000")
        )
        assertEquals(null, TokenManager.normalizeBaseUrl("   "))
    }
}
