package com.example.simgame

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private enum class Lang { AR, EN }

    private data class LogEntry(
        val key: String,
        val turn: Int,
        val arg: String = ""
    )

    private var lang = Lang.AR
    private var turn = 1
    private var budget = 1000
    private var power = 40
    private var morale = 75
    private var isGameOver = false
    private var endState: String? = null // "WIN" or "LOSS"

    private lateinit var root: LinearLayout
    private lateinit var titleView: TextView
    private lateinit var btnLang: Button
    private lateinit var statsView: TextView
    private lateinit var statusView: TextView
    private lateinit var btnTrain: Button
    private lateinit var btnTrade: Button
    private lateinit var btnRest: Button
    private lateinit var btnReset: Button
    private lateinit var logView: TextView

    private val logs = mutableListOf<LogEntry>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(36, 48, 36, 36)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 20)
        }

        titleView = TextView(this).apply {
            textSize = 20f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        btnLang = Button(this).apply {
            setTextColor(Color.parseColor("#0F172A"))
            setBackgroundColor(Color.parseColor("#38BDF8"))
            setOnClickListener {
                lang = if (lang == Lang.AR) Lang.EN else Lang.AR
                applyLanguageDirection()
                refreshUi()
            }
        }

        topBar.addView(titleView)
        topBar.addView(btnLang)

        statsView = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.parseColor("#E2E8F0"))
            setBackgroundColor(Color.parseColor("#1E293B"))
            setPadding(28, 24, 28, 24)
        }

        statusView = TextView(this).apply {
            textSize = 14f
            setPadding(0, 16, 0, 16)
        }

        btnTrain = makeButton("#0284C7") {
            performAction(cost = 250, dPower = 15, dMorale = -8, logKey = "TRAIN")
        }
        btnTrade = makeButton("#0284C7") {
            performAction(cost = -320, dPower = 0, dMorale = -6, logKey = "TRADE")
        }
        btnRest = makeButton("#0284C7") {
            performAction(cost = 100, dPower = -2, dMorale = 18, logKey = "REST")
        }
        btnReset = makeButton("#334155") {
            resetGame()
        }

        logView = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(12, 12, 12, 12)
        }

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#111827"))
            addView(logView)
        }

        root.addView(topBar)
        root.addView(statsView)
        root.addView(statusView)
        root.addView(btnTrain)
        root.addView(btnTrade)
        root.addView(btnRest)
        root.addView(btnReset)

        val logParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            0,
            1f
        ).apply { topMargin = 20 }
        root.addView(scroll, logParams)

        setContentView(root)
        addLog("START", 1)
        applyLanguageDirection()
        refreshUi()
    }

    private fun applyLanguageDirection() {
        val dir = if (lang == Lang.AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        root.layoutDirection = dir
        val align = if (lang == Lang.AR) Gravity.END else Gravity.START
        titleView.gravity = align
        statsView.gravity = align
        statusView.gravity = align
        logView.gravity = align
    }

    private fun makeButton(bgHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor(bgHex))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 14 }
            layoutParams = params
            setOnClickListener { onClick() }
        }
    }

    private fun performAction(cost: Int, dPower: Int, dMorale: Int, logKey: String) {
        if (isGameOver) return

        val currentTurn = turn
        budget -= cost
        power = (power + dPower).coerceAtLeast(0)
        morale = (morale + dMorale).coerceIn(0, 100)
        addLog(logKey, currentTurn)

        // دورة المحاكاة (Tick): صيانة + حدث عشوائي
        budget -= 90
        applyRandomEvent(currentTurn)

        turn += 1
        checkEndConditions()
        refreshUi()
    }

    private fun applyRandomEvent(currentTurn: Int) {
        when (Random.nextInt(4)) {
            0 -> {
                budget += 140
                addLog("EVT_AID", currentTurn)
            }
            1 -> {
                morale = (morale - 10).coerceIn(0, 100)
                addLog("EVT_FATIGUE", currentTurn)
            }
            2 -> {
                power = (power + 5).coerceAtMost(100)
                addLog("EVT_BOOST", currentTurn)
            }
            else -> {
                budget -= 110
                addLog("EVT_FAULT", currentTurn)
            }
        }
    }

    private fun checkEndConditions() {
        when {
            power >= 100 -> {
                isGameOver = true
                endState = "WIN"
            }
            budget < -400 || morale <= 0 -> {
                isGameOver = true
                endState = "LOSS"
            }
            else -> {
                isGameOver = false
                endState = null
            }
        }
    }

    private fun resetGame() {
        turn = 1
        budget = 1000
        power = 40
        morale = 75
        isGameOver = false
        endState = null
        logs.clear()
        addLog("RESET", 1)
        refreshUi()
    }

    private fun addLog(key: String, turnNum: Int, arg: String = "") {
        logs.add(0, LogEntry(key, turnNum, arg))
        if (logs.size > 30) logs.removeLast()
    }

    private fun tr(key: String, t: Int = turn): String {
        return when (lang) {
            Lang.AR -> when (key) {
                "START" -> "بدأت المحاكاة. الهدف: قوة 100."
                "RESET" -> "تمت إعادة تشغيل المحاكاة."
                "TRAIN" -> "جولة $t: تدريب وتطوير."
                "TRADE" -> "جولة $t: إمداد وتجارة."
                "REST" -> "جولة $t: راحة وتحفيز."
                "EVT_AID" -> "حدث: دعم طارئ (+140$)."
                "EVT_FATIGUE" -> "حدث: إرهاق تشغيلي (-10 معنويات)."
                "EVT_BOOST" -> "حدث: تحسن تكتيكي (+5 قوة)."
                else -> "حدث: عطل معدات (-110$)."
            }
            Lang.EN -> when (key) {
                "START" -> "Simulation started. Goal: 100 Power."
                "RESET" -> "Simulation reset."
                "TRAIN" -> "Turn $t: Training & upgrade."
                "TRADE" -> "Turn $t: Supply & trade."
                "REST" -> "Turn $t: Rest & morale boost."
                "EVT_AID" -> "Event: Emergency aid (+$140)."
                "EVT_FATIGUE" -> "Event: Fatigue (-10 morale)."
                "EVT_BOOST" -> "Event: Tactical gain (+5 power)."
                else -> "Event: Equipment fault (-$110)."
            }
        }
    }

    private fun refreshUi() {
        if (lang == Lang.AR) {
            titleView.text = "محاكاة القيادة والموارد"
            btnLang.text = "EN"
            btnTrain.text = "تدريب (-250$ | +15 قوة)"
            btnTrade.text = "إمداد (+320$ | -6 معنويات)"
            btnRest.text = "راحة (-100$ | +18 معنويات)"
            btnReset.text = "إعادة البدء"
            statsView.text = "الجولة: $turn | الميزانية: $budget$\nالقوة: $power/100 | المعنويات: $morale%"

            when (endState) {
                "WIN" -> {
                    statusView.text = "انتصار! وصلت إلى القوة القصوى في $turn جولات."
                    statusView.setTextColor(Color.parseColor("#4ADE80"))
                }
                "LOSS" -> {
                    statusView.text = "انتهت المحاكاة: انهيار الموارد أو المعنويات."
                    statusView.setTextColor(Color.parseColor("#F87171"))
                }
                else -> {
                    statusView.text = "الحالة: مستمرة — وازن بين المال والمعنويات."
                    statusView.setTextColor(Color.parseColor("#38BDF8"))
                }
            }
        } else {
            titleView.text = "Command & Resource Sim"
            btnLang.text = "عربي"
            btnTrain.text = "Train (-$250 | +15 Power)"
            btnTrade.text = "Trade (+$320 | -6 Morale)"
            btnRest.text = "Rest (-$100 | +18 Morale)"
            btnReset.text = "Restart"
            statsView.text = "Turn: $turn | Budget: $$budget\nPower: $power/100 | Morale: $morale%"

            when (endState) {
                "WIN" -> {
                    statusView.text = "Victory! Reached max power in $turn turns."
                    statusView.setTextColor(Color.parseColor("#4ADE80"))
                }
                "LOSS" -> {
                    statusView.text = "Game over: resources or morale collapsed."
                    statusView.setTextColor(Color.parseColor("#F87171"))
                }
                else -> {
                    statusView.text = "Status: Active — balance budget and morale."
                    statusView.setTextColor(Color.parseColor("#38BDF8"))
                }
            }
        }

        logView.text = logs.joinToString("\n") { "• ${tr(it.key, it.turn)}" }
    }
}
