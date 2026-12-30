package com.kirillmatrp.bydpi

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.util.concurrent.Executors
import kotlin.system.measureTimeMillis

class MainActivity : Activity() {
    private val worker = Executors.newFixedThreadPool(4)
    private lateinit var results: LinearLayout
    private lateinit var runButton: Button
    private lateinit var overallStatus: TextView
    private var running = false

    private val background = Color.rgb(11, 18, 32)
    private val panel = Color.rgb(20, 30, 48)
    private val muted = Color.rgb(148, 163, 184)
    private val bright = Color.rgb(226, 232, 240)
    private val blue = Color.rgb(59, 130, 246)
    private val green = Color.rgb(52, 211, 153)
    private val red = Color.rgb(248, 113, 113)
    private val yellow = Color.rgb(250, 204, 21)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        window.decorView.systemUiVisibility = 0

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
            setBackgroundColor(background)
        }
        val scroll = ScrollView(this).apply {
            fillViewport = true
            addView(page)
        }

        page.addView(label("BYEDPI  /  NETWORK CHECK", 12f, blue, true))
        page.addView(space(12))
        page.addView(label("Проверка соединения", 28f, bright, true))
        page.addView(space(8))
        page.addView(label(
            "Диагностика DNS и HTTPS для YouTube и Discord. Приложение не меняет настройки сети и не перенаправляет трафик.",
            14f, muted
        ))
        page.addView(space(20))

        val statusCard = card()
        statusCard.addView(label("ОБЩИЙ СТАТУС", 11f, muted, true))
        statusCard.addView(space(8))
        overallStatus = label("Ожидание проверки", 18f, bright, true)
        statusCard.addView(overallStatus)
        page.addView(statusCard)
        page.addView(space(14))

        runButton = Button(this).apply {
            text = "НАЧАТЬ ПРОВЕРКУ"
            isAllCaps = false
            textSize = 15f
            setTextColor(Color.WHITE)
            background = rounded(blue, 14)
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setOnClickListener { runChecks() }
        }
        page.addView(runButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
        ))
        page.addView(space(22))
        page.addView(label("РЕЗУЛЬТАТЫ", 12f, muted, true))
        page.addView(space(10))

        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(results)
        page.addView(space(18))
        page.addView(label("Проверки выполняются через стандартные DNS- и HTTPS-запросы Android. Результат зависит от текущей сети, DNS-сервера и доступности сайтов.", 12f, muted))
        setContentView(scroll)
        showInitialRows()
    }

    private fun showInitialRows() {
        results.removeAllViews()
        addResultCard("DNS · youtube.com", "Ожидает запуска", muted)
        addResultCard("DNS · www.youtube.com", "Ожидает запуска", muted)
        addResultCard("DNS · googlevideo.com", "Ожидает запуска", muted)
        addResultCard("DNS · discord.com", "Ожидает запуска", muted)
        addResultCard("HTTPS · YouTube", "Ожидает запуска", muted)
        addResultCard("HTTPS · Discord", "Ожидает запуска", muted)
    }

    private fun runChecks() {
        if (running) return
        running = true
        runButton.isEnabled = false
        runButton.text = "ПРОВЕРКА..."
        overallStatus.text = "Выполняются сетевые запросы"
        overallStatus.setTextColor(yellow)
        showInitialRows()

        val hosts = listOf("youtube.com", "www.youtube.com", "googlevideo.com", "discord.com")
        hosts.forEachIndexed { index, host ->
            worker.execute {
                val result = try {
                    var address = ""
                    val elapsed = measureTimeMillis {
                        address = InetAddress.getAllByName(host)
                            .firstOrNull()?.hostAddress ?: throw IllegalStateException("Нет IP-адреса")
                    }
                    CheckResult(true, "Найден IP: $address · $elapsed мс")
                } catch (e: Exception) {
                    CheckResult(false, "DNS не ответил: ${e.message ?: "ошибка"}")
                }
                runOnUiThread { updateRow(index, result) }
            }
        }

        val httpsTargets = listOf(
            "YouTube" to "https://www.youtube.com/generate_204",
            "Discord" to "https://discord.com/"
        )
        httpsTargets.forEachIndexed { offset, target ->
            worker.execute {
                val result = checkHttps(target.second)
                runOnUiThread { updateRow(offset + 4, result) }
            }
        }

        worker.execute {
            // All six jobs are submitted before this completion marker.
            // A short polling loop waits for their UI callbacks to finish.
            while (true) {
                Thread.sleep(150)
                val finished = completedChecks
                if (finished >= 6) break
            }
            runOnUiThread {
                running = false
                runButton.isEnabled = true
                runButton.text = "ПОВТОРИТЬ ПРОВЕРКУ"
                overallStatus.text = "Проверка завершена"
                overallStatus.setTextColor(green)
                completedChecks = 0
            }
        }
    }

    @Volatile
    private var completedChecks = 0

    private fun updateRow(index: Int, result: CheckResult) {
        if (index in 0 until results.childCount) {
            val card = results.getChildAt(index) as? LinearLayout ?: return
            val detail = card.getChildAt(2) as? TextView
            detail?.text = result.message
            detail?.setTextColor(if (result.ok) green else red)
        }
        completedChecks += 1
        val failed = !result.ok
        if (failed) {
            overallStatus.text = "Есть проблемы — смотри результаты ниже"
            overallStatus.setTextColor(yellow)
        }
    }

    private fun checkHttps(address: String): CheckResult {
        var connection: HttpURLConnection? = null
        return try {
            val started = System.currentTimeMillis()
            connection = (URL(address).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                requestMethod = "GET"
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "ByeDPI-Network-Check/1.0")
            }
            val code = connection.responseCode
            val duration = System.currentTimeMillis() - started
            val ok = code in 200..399
            CheckResult(ok, "HTTP $code · $duration мс")
        } catch (e: Exception) {
            CheckResult(false, "HTTPS не прошёл: ${e.message ?: "ошибка"}")
        } finally {
            connection?.disconnect()
        }
    }

    private data class CheckResult(val ok: Boolean, val message: String)

    private fun addResultCard(title: String, detail: String, color: Int) {
        val box = card()
        box.addView(label(title, 14f, bright, true))
        box.addView(space(6))
        box.addView(label(detail, 12f, color))
        results.addView(box, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(9) })
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = rounded(panel, 16)
    }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun space(height: Int) = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }
}
