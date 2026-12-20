package com.acting.app

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private enum class Lang { AR, EN }

    private data class FlashCard(
        val id: Int,
        val titleAr: String,
        val titleEn: String,
        val category: String, // "productivity", "study", "tools"
        val frontAr: String,
        val frontEn: String,
        val backAr: String,
        val backEn: String,
        var isPinned: Boolean = false,
        var isFlipped: Boolean = false
    )

    private var lang = Lang.AR
    private var selectedCategory = "all"
    private var searchQuery = ""
    private var nextId = 5

    private val cards = mutableListOf(
        FlashCard(
            id = 1,
            titleAr = "دوائر التمرين السريعة",
            titleEn = "Quick Workout Circuits",
            category = "productivity",
            frontAr = "اضغط لقلب البطاقة ↻",
            frontEn = "Tap to flip ↻",
            backAr = "5 عقلة / 10 ضغط / 15 سكوات ضمن دائرة مستمرة لمدة 20 دقيقة.",
            backEn = "5 pull-ups / 10 push-ups / 15 squats in a 20-minute continuous circuit.",
            isPinned = true
        ),
        FlashCard(
            id = 2,
            titleAr = "ملخصات النقاط المحورية",
            titleEn = "Key-Point Summaries",
            category = "study",
            frontAr = "اضغط لقلب البطاقة ↻",
            frontEn = "Tap to flip ↻",
            backAr = "اختصر التعريف إلى 5 نقاط رئيسية ثم وسّعها بالروابط القانونية.",
            backEn = "Condense the definition into 5 core points, then expand with connectors."
        ),
        FlashCard(
            id = 3,
            titleAr = "جرد الملحقات والمخزون",
            titleEn = "Accessories Inventory",
            category = "tools",
            frontAr = "اضغط لقلب البطاقة ↻",
            frontEn = "Tap to flip ↻",
            backAr = "متابعة الكميات المتوفرة والطلبات الجاهزة للتسليم السريع.",
            backEn = "Track available stock and orders ready for quick delivery."
        ),
        FlashCard(
            id = 4,
            titleAr = "ملاحظات بلا إنترنت",
            titleEn = "Offline Notes",
            category = "tools",
            frontAr = "اضغط لقلب البطاقة ↻",
            frontEn = "Tap to flip ↻",
            backAr = "مسودة محلية سريعة تعمل على الشبكة الداخلية دون اتصال خارجي.",
            backEn = "Fast local draft working on internal network without internet."
        )
    )

    private lateinit var root: LinearLayout
    private lateinit var titleView: TextView
    private lateinit var pinCountView: TextView
    private lateinit var btnLang: Button
    private lateinit var btnFlipAll: Button
    private lateinit var btnAdd: Button
    private lateinit var searchInput: EditText
    private lateinit var chipContainer: LinearLayout
    private lateinit var cardsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(dp(16), dp(22), dp(16), dp(14))
        }

        // الشريط العلوي
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(12))
        }

        titleView = TextView(this).apply {
            textSize = 19f
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        pinCountView = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#FACC15"))
            background = roundedBg("#1E293B", "#334155", 20f)
            setPadding(dp(10), dp(6), dp(10), dp(6))
        }

        btnLang = smallActionButton("EN", "#38BDF8", "#0F172A") {
            lang = if (lang == Lang.AR) Lang.EN else Lang.AR
            applyDirection()
            refreshAll()
        }

        header.addView(titleView)
        header.addView(pinCountView)
        header.addView(spacer(dp(8)))
        header.addView(btnLang)

        // أزرار التحكم السريعة
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(10))
        }

        btnFlipAll = smallActionButton("", "#1E293B", "#38BDF8") {
            val shouldFlip = cards.any { !it.isFlipped }
            cards.forEach { it.isFlipped = shouldFlip }
            renderCards()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        btnAdd = smallActionButton("", "#0284C7", "#FFFFFF") {
            showAddCardDialog()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        actionsRow.addView(btnFlipAll)
        actionsRow.addView(spacer(dp(8)))
        actionsRow.addView(btnAdd)

        // شريط البحث
        searchInput = EditText(this).apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#94A3B8"))
            textSize = 14f
            background = roundedBg("#1E293B", "#334155", 14f)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString()?.trim().orEmpty()
                    renderCards()
                }
                override fun afterTextChanged(s: Editable?) {}
            })
        }

        // شريط التصنيفات (Chips)
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, dp(10), 0, dp(10))
        }
        chipContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        chipScroll.addView(chipContainer)

        // قائمة البطاقات
        val listScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        cardsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(2), 0, dp(20))
        }
        listScroll.addView(cardsContainer)

        root.addView(header)
        root.addView(actionsRow)
        root.addView(searchInput)
        root.addView(chipScroll)
        root.addView(listScroll)

        setContentView(root)
        applyDirection()
        refreshAll()
    }

    private fun applyDirection() {
        val dir = if (lang == Lang.AR) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        root.layoutDirection = dir
        titleView.gravity = if (lang == Lang.AR) Gravity.END else Gravity.START
        searchInput.gravity = if (lang == Lang.AR) Gravity.END else Gravity.START
    }

    private fun refreshAll() {
        titleView.text = if (lang == Lang.AR) "استوديو البطاقات 3D" else "3D Cards Studio"
        btnLang.text = if (lang == Lang.AR) "EN" else "عربي"
        btnFlipAll.text = if (lang == Lang.AR) "قلب الكل ↻" else "Flip All ↻"
        btnAdd.text = if (lang == Lang.AR) "+ بطاقة جديدة" else "+ New Card"
        searchInput.hint = if (lang == Lang.AR) "ابحث في العناوين أو التفاصيل..." else "Search titles or details..."
        renderChips()
        renderCards()
    }

    private fun renderChips() {
        chipContainer.removeAllViews()
        val categories = listOf(
            "all" to (if (lang == Lang.AR) "الكل" else "All"),
            "productivity" to (if (lang == Lang.AR) "إنتاجية" else "Productivity"),
            "study" to (if (lang == Lang.AR) "دراسة" else "Study"),
            "tools" to (if (lang == Lang.AR) "أدوات" else "Tools")
        )

        categories.forEach { (key, label) ->
            val selected = key == selectedCategory
            val chip = TextView(this).apply {
                text = label
                textSize = 13f
                setTextColor(if (selected) Color.parseColor("#0F172A") else Color.parseColor("#E2E8F0"))
                background = roundedBg(
                    if (selected) "#38BDF8" else "#1E293B",
                    if (selected) "#38BDF8" else "#334155",
                    99f
                )
                setPadding(dp(14), dp(7), dp(14), dp(7))
                setOnClickListener {
                    selectedCategory = key
                    renderChips()
                    renderCards()
                }
            }
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(8)
            }
            chipContainer.addView(chip, lp)
        }
    }

    private fun renderCards() {
        cardsContainer.removeAllViews()
        val pinnedTotal = cards.count { it.isPinned }
        pinCountView.text = if (lang == Lang.AR) "مثبت: $pinnedTotal" else "Pinned: $pinnedTotal"

        val q = searchQuery.lowercase()
        val filtered = cards
            .filter { c ->
                val catOk = selectedCategory == "all" || c.category == selectedCategory
                val textOk = q.isEmpty() ||
                    c.titleAr.lowercase().contains(q) ||
                    c.titleEn.lowercase().contains(q) ||
                    c.backAr.lowercase().contains(q) ||
                    c.backEn.lowercase().contains(q)
                catOk && textOk
            }
            .sortedByDescending { it.isPinned }

        if (filtered.isEmpty()) {
            val emptyView = TextView(this).apply {
                text = if (lang == Lang.AR) "لا توجد بطاقات مطابقة." else "No matching cards."
                textSize = 14f
                setTextColor(Color.parseColor("#94A3B8"))
                gravity = Gravity.CENTER
                setPadding(0, dp(40), 0, dp(40))
            }
            cardsContainer.addView(emptyView)
            return
        }

        filtered.forEach { card ->
            val cardView = buildFlippableCardView(card)
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(12)
            }
            cardsContainer.addView(cardView, lp)
        }
    }

    private fun buildFlippableCardView(card: FlashCard): View {
        val frame = FrameLayout(this).apply {
            cameraDistance = 12000f * resources.displayMetrics.density
            minimumHeight = dp(118)
        }

        val contentBox = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val badgeView = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.parseColor("#7DD3FC"))
        }

        val mainText = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
            setPadding(0, dp(4), 0, dp(4))
        }

        val subText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#CBD5E1"))
        }

        textCol.addView(badgeView)
        textCol.addView(mainText)
        textCol.addView(subText)

        val pinBtn = TextView(this).apply {
            textSize = 12f
            setPadding(dp(10), dp(7), dp(10), dp(7))
            setOnClickListener {
                card.isPinned = !card.isPinned
                renderCards()
            }
        }

        contentBox.addView(textCol)
        contentBox.addView(spacer(dp(10)))
        contentBox.addView(pinBtn)
        frame.addView(contentBox)

        fun updateFace() {
            val border = if (card.isPinned) "#38BDF8" else "#334155"
            val bg = if (card.isFlipped) "#172554" else "#1E293B"
            frame.background = roundedBg(bg, border, 18f)

            val catLabel = categoryLabel(card.category)
            badgeView.text = if (card.isFlipped) {
                if (lang == Lang.AR) "تفاصيل • $catLabel" else "Details • $catLabel"
            } else {
                catLabel
            }

            if (card.isFlipped) {
                mainText.textSize = 14f
                mainText.text = if (lang == Lang.AR) card.backAr else card.backEn
                subText.text = if (lang == Lang.AR) "اضغط للعودة للوجه الأمامي" else "Tap to return to front"
            } else {
                mainText.textSize = 16f
                mainText.text = if (lang == Lang.AR) card.titleAr else card.titleEn
                subText.text = if (lang == Lang.AR) card.frontAr else card.frontEn
            }

            pinBtn.text = if (card.isPinned) {
                if (lang == Lang.AR) "مثبت ✓" else "Pinned ✓"
            } else {
                if (lang == Lang.AR) "تثبيت" else "Pin"
            }
            pinBtn.setTextColor(Color.parseColor("#0F172A"))
            pinBtn.background = roundedBg(
                if (card.isPinned) "#FACC15" else "#38BDF8",
                if (card.isPinned) "#FACC15" else "#38BDF8",
                10f
            )
        }

        updateFace()

        frame.setOnClickListener {
            val firstHalf = ObjectAnimator.ofFloat(frame, "rotationY", 0f, 90f).apply {
                duration = 170
                interpolator = AccelerateDecelerateInterpolator()
            }
            val secondHalf = ObjectAnimator.ofFloat(frame, "rotationY", -90f, 0f).apply {
                duration = 190
                interpolator = AccelerateDecelerateInterpolator()
            }
            firstHalf.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    card.isFlipped = !card.isFlipped
                    updateFace()
                    secondHalf.start()
                }
            })
            firstHalf.start()
        }

        return frame
    }

    private fun showAddCardDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }

        val titleInput = EditText(this).apply {
            hint = if (lang == Lang.AR) "عنوان البطاقة" else "Card title"
        }
        val detailsInput = EditText(this).apply {
            hint = if (lang == Lang.AR) "محتوى الوجه الخلفي" else "Back side details"
        }
        box.addView(titleInput)
        box.addView(detailsInput)

        AlertDialog.Builder(this)
            .setTitle(if (lang == Lang.AR) "إضافة بطاقة جديدة" else "Add New Card")
            .setView(box)
            .setNegativeButton(if (lang == Lang.AR) "إلغاء" else "Cancel", null)
            .setPositiveButton(if (lang == Lang.AR) "إضافة" else "Add") { _, _ ->
                val title = titleInput.text.toString().trim()
                if (title.isNotEmpty()) {
                    val details = detailsInput.text.toString().trim().ifEmpty {
                        if (lang == Lang.AR) "تفاصيل إضافية للبطاقة." else "Additional card details."
                    }
                    cards.add(
                        0,
                        FlashCard(
                            id = nextId++,
                            titleAr = title,
                            titleEn = title,
                            category = if (selectedCategory == "all") "study" else selectedCategory,
                            frontAr = "اضغط لقلب البطاقة ↻",
                            frontEn = "Tap to flip ↻",
                            backAr = details,
                            backEn = details
                        )
                    )
                    renderCards()
                }
            }
            .show()
    }

    private fun categoryLabel(key: String): String {
        return when (key) {
            "productivity" -> if (lang == Lang.AR) "إنتاجية" else "Productivity"
            "study" -> if (lang == Lang.AR) "دراسة" else "Study"
            else -> if (lang == Lang.AR) "أدوات" else "Tools"
        }
    }

    private fun smallActionButton(
        text: String,
        bgHex: String,
        textHex: String,
        onClick: () -> Unit
    ): Button {
        return Button(this).apply {
            this.text = text
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.parseColor(textHex))
            background = roundedBg(bgHex, bgHex, 12f)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { onClick() }
        }
    }

    private fun roundedBg(fillHex: String, strokeHex: String, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            setStroke(dp(1), Color.parseColor(strokeHex))
            cornerRadius = radiusDp * resources.displayMetrics.density
        }
    }

    private fun spacer(widthPx: Int): View {
        return View(this).apply {
            layoutParams = LinearLayout.LayoutParams(widthPx, 1)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
