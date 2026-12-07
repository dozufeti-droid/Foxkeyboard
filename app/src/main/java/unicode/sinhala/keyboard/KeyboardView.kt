package unicode.sinhala.keyboard

import android.annotation.SuppressLint
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.util.Log
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import unicode.sinhala.com.R
import unicode.sinhala.com.databinding.KeyboardLayoutBinding
import unicode.sinhala.keyboard.ai.FoxTargetLanguage
import unicode.sinhala.keyboard.clipboard.ClipboardAdapter
import unicode.sinhala.keyboard.clipboard.ClipboardHistoryManager
import kotlin.math.max
import kotlin.math.min

@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class KeyboardView(
    context: Context,
    private val clickListener: ClickListener,
    private val swipeListener: SwipeListener,
    private var rowHeight: Int,
    private val darkTheme: Boolean,
    keyBorders: Boolean,
    private val swipeToErase: Boolean,
    private val swipeToMoveCursor: Boolean,
    private var textSize: Int
) : LinearLayout(context) {

    interface ClickListener {
        fun letterOrSymbolClick(tag: String)
        fun emojiClick(tag: String)
        fun numberClick(tag: String)
        fun functionClick(type: Function)
        fun specialClick(tag: String)
        fun pasteLiteral(text: String)
        fun onClipboardHistoryChanged()
        fun canAccessClipboardHistory(): Boolean
    }

    interface SwipeListener {
        fun eraseDo()
        fun eraseUndo()
        fun eraseDone()
        fun moveRight()
        fun moveLeft()
    }

    private var lastBackspaceDownTime = 0L
    // Presentation-only. The language selected in Settings remains unchanged.
    private var symbolTypographyActive = false
    private var englishLetterFace = false
    private var lastFace: Triple<KeyboardLayout, Boolean, Boolean>? = null
    private var lastLetterKeys: Map<String, String>? = null

    var keyboardVisible = false

    private lateinit var binding: KeyboardLayoutBinding
    private lateinit var emojiAdapter: EmojiAdapter
    private var emojiCategoryIndex = 0
    private var emojiSearchActive = false
    private var clipboardAdapter: ClipboardAdapter? = null
    private var targetLanguageAdapter: FoxLanguageGridAdapter? = null

    val aiEnglishView: TextView
        get() = findViewById(R.id.ai_english)

    val aiKoreanView: TextView
        get() = findViewById(R.id.ai_korean)

    fun setAiTranslationClickListener(
        onRequest: () -> Unit
    ) {
        aiEnglishView.setOnClickListener {
            onRequest()
        }

        aiKoreanView.setOnClickListener {
            onRequest()
        }
    }

    val aiSinhalaButtonView: TextView
        get() = findViewById(R.id.ai_sinhala_button)

    val aiSinhalaTextView: TextView
        get() = findViewById(R.id.ai_sinhala_text)

    val aiSinhalaPanelView: View
        get() = findViewById(R.id.ai_sinhala_panel)

    val viewBlank1: View get() = binding.blank1
    val viewBlank2: View get() = binding.blank2
    val buttonColon: KeyboardButton get() = binding.colonWijesekara
    val buttonActionShift: ImageView get() = binding.shift

    val buttonSpecialComma: KeyboardButton get() = binding.comma
    val buttonSpecialCommaWijesekara: KeyboardButton get() = binding.commaWijesekara
    val buttonActionAction: ImageView get() = binding.action

    private val backspaceRepeater = flow<Unit> {
        while (true) {
            val currentTimeMillis = System.currentTimeMillis()
            val timeSinceLastDown = currentTimeMillis - lastBackspaceDownTime
            delay(
                when {
                    timeSinceLastDown > 2000 -> 50L
                    timeSinceLastDown > 1000 -> 64L
                    timeSinceLastDown > 500 -> 128L
                    else -> 500L
                }
            )
            clickListener.functionClick(Function.BACKSPACE)
        }
    }
    private var backspaceRepeaterJob: Job? = null

    fun stopBackspaceRepeat() {
        backspaceRepeaterJob?.cancel()
        backspaceRepeaterJob = null
    }

    private var swipeStepStartX: Float = 0F
    private val swipeStepDistance: Float = resources.displayMetrics.widthPixels / 15f
    private var startIgnoreSwipe = false
    private var currentSwipeActionType = SwipeActionType.NONE
    private var swipeStartedOnBackspace = false
    private var swipeStartedOnSpace = false

    private enum class SwipeActionType { ERASE, MOVE_CURSOR, NONE }

    // Follow the real row geometry as compact symbol rows change their height.
    private fun bottomRowTopForSwipes(): Float {
        if (!::binding.isInitialized || binding.keyboardRows.visibility != VISIBLE) {
            return rowHeight * 4f
        }
        return try {
            val rect = android.graphics.Rect(0, 0, binding.keyRow5.width, binding.keyRow5.height)
            offsetDescendantRectToMyCoords(binding.keyRow5, rect)
            rect.top.toFloat()
        } catch (_: IllegalArgumentException) {
            rowHeight * 4f
        }
    }

    private fun bodyTopForSwipes(): Float {
        val rect = android.graphics.Rect(0, 0, binding.keyboardBody.width, binding.keyboardBody.height)
        offsetDescendantRectToMyCoords(binding.keyboardBody, rect)
        return rect.top.toFloat()
    }

    private fun hitKey(key: View, event: MotionEvent): Boolean {
        val rect = android.graphics.Rect(0, 0, key.width, key.height)
        offsetDescendantRectToMyCoords(key, rect)
        return rect.contains(event.x.toInt(), event.y.toInt())
    }

    override fun onInterceptTouchEvent(ev: MotionEvent?): Boolean {
        // The emoji grid and category strip own their scrolling gestures.
        if (::binding.isInitialized && (binding.keyboardRows.visibility != VISIBLE ||
            (ev != null && ev.y < bodyTopForSwipes()))) return super.onInterceptTouchEvent(ev)
        if (swipeToErase || swipeToMoveCursor) {
            if (ev != null && ev.pointerCount > 1) startIgnoreSwipe = true
            when (ev?.action) {
                MotionEvent.ACTION_DOWN -> {
                    currentSwipeActionType = SwipeActionType.NONE
                    startIgnoreSwipe = ev.pointerCount > 1
                    swipeStepStartX = ev.x
                    swipeStartedOnBackspace = hitKey(binding.backspace, ev)
                    swipeStartedOnSpace = hitKey(binding.space, ev)
                }

                MotionEvent.ACTION_MOVE -> {
                    if (!startIgnoreSwipe) {
                        val distanceFromDownX: Float = swipeStepStartX - ev.x

                        if (swipeToErase && swipeStartedOnBackspace && distanceFromDownX > swipeStepDistance)
                            currentSwipeActionType = SwipeActionType.ERASE
                        else if (swipeToMoveCursor && swipeStartedOnSpace && (distanceFromDownX > swipeStepDistance || distanceFromDownX < -swipeStepDistance))
                            currentSwipeActionType = SwipeActionType.MOVE_CURSOR

                        return currentSwipeActionType != SwipeActionType.NONE
                    }
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    startIgnoreSwipe = false
                    swipeStartedOnBackspace = false
                    swipeStartedOnSpace = false
                }
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        when (event?.action) {
            MotionEvent.ACTION_MOVE -> {
                val swipeDistance = swipeStepStartX - event.x
                if (swipeDistance > swipeStepDistance) {
                    when (currentSwipeActionType) {
                        SwipeActionType.ERASE -> swipeListener.eraseDo()
                        SwipeActionType.MOVE_CURSOR -> swipeListener.moveLeft()
                        SwipeActionType.NONE -> {}
                    }
                    swipeStepStartX = event.x
                    return true // Swipe handled
                } else if (swipeDistance < -swipeStepDistance) {
                    when (currentSwipeActionType) {
                        SwipeActionType.ERASE -> swipeListener.eraseUndo()
                        SwipeActionType.MOVE_CURSOR -> swipeListener.moveRight()
                        SwipeActionType.NONE -> {}
                    }
                    swipeStepStartX = event.x
                    return true // Swipe handled
                }

            }

            MotionEvent.ACTION_UP -> {
                if (currentSwipeActionType != SwipeActionType.NONE) {
                    swipeListener.eraseDone()
                    if (event.pointerCount == 1) startIgnoreSwipe = false
                    return true // Consume the ACTION_UP that ends a swipe
                }

            }
        }

        return false
    }

    init {
        // Helakuru-inspired UI experiment: dark keys without individual borders.
        // This branch is isolated; the original theme logic remains in backup.
        val style = R.style.FoxHelakuruFlat

        val contextThemeWrapper = ContextThemeWrapper(context, style)

        try {
            binding =
                KeyboardLayoutBinding.inflate(LayoutInflater.from(contextThemeWrapper), this, true)
        } catch (t: Throwable) {
            Log.e("KeyboardView", "Themed inflation failed, falling back to default inflater", t)
            try {

                val root =
                    LayoutInflater.from(context).inflate(R.layout.keyboard_layout, this, true)
                binding = KeyboardLayoutBinding.bind(root)
            } catch (fallbackT: Throwable) {

                Log.e(
                    "KeyboardView",
                    "FATAL: Default inflation also failed. The layout XML is likely invalid.",
                    fallbackT
                )
                throw RuntimeException("Failed to inflate keyboard layout.", fallbackT)
            }
        }

        // Do not paint branding over key labels or run a decorative animation.
        // Full key-cell touch targets, with no separate letter tile visuals.
        // Match the supplied screenshot's charcoal background (#273238).
        val flatBackground = Color.rgb(38, 47, 54)
        binding.root.setBackgroundColor(flatBackground)
        binding.keyboardRows.setBackgroundColor(flatBackground)
        val toolbarBackground = 0xFF1C2429.toInt()
        binding.topBar.setBackgroundColor(toolbarBackground)
        binding.toolbarButtons.setBackgroundColor(toolbarBackground)
        binding.suggestionContainer.root.setBackgroundColor(toolbarBackground)
        binding.root.findViewById<View>(R.id.ai_translation_rows)?.setBackgroundColor(0xFF273238.toInt())
        binding.emojiView.root.setBackgroundColor(flatBackground)
        binding.clipboardView.root.setBackgroundColor(flatBackground)
        binding.targetLanguageView.root.setBackgroundColor(flatBackground)
        binding.numpadView.root.setBackgroundColor(flatBackground)
        for (row in listOf(binding.keyRow2, binding.keyRow3, binding.keyRow4)) {
            for (child in row.children) {
                if (child is KeyboardButton) {
                    child.background = AppCompatResources.getDrawable(
                        contextThemeWrapper, R.drawable.fox_flat_letter_key
                    )
                }
            }
        }

        try {
            binding.keyRow1.layoutParams.height = rowHeight
            binding.keyRow2.layoutParams.height = rowHeight
            binding.keyRow3.layoutParams.height = rowHeight
            binding.keyRow4.layoutParams.height = rowHeight
            binding.keyRow5.layoutParams.height = rowHeight

            for (row in binding.keyboardRows.children)
                if (row is LinearLayout)
                    for (button in row.children)
                        if (button is KeyboardButton)
                            button.textSize = textSize.toFloat()
            applyCompactKeyMetrics()

            // The emoji bar is always 48dp high; don't derive icon padding from letter-row height.
            enlargeEmojiDeleteIcon()


            binding.n0.clickListener = { clickListener.numberClick(it) }
            binding.n1.clickListener = { clickListener.numberClick(it) }
            binding.n2.clickListener = { clickListener.numberClick(it) }
            binding.n3.clickListener = { clickListener.numberClick(it) }
            binding.n4.clickListener = { clickListener.numberClick(it) }
            binding.n5.clickListener = { clickListener.numberClick(it) }
            binding.n6.clickListener = { clickListener.numberClick(it) }
            binding.n7.clickListener = { clickListener.numberClick(it) }
            binding.n8.clickListener = { clickListener.numberClick(it) }
            binding.n9.clickListener = { clickListener.numberClick(it) }

            binding.lA.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lB.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lC.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lD.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lE.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lF.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lG.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lH.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lI.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lJ.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lK.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lL.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lM.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lN.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lO.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lP.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lQ.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lR.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lS.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lT.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lU.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lV.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lW.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lX.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lY.clickListener = { clickListener.letterOrSymbolClick(it) }
            binding.lZ.clickListener = { clickListener.letterOrSymbolClick(it) }

            binding.symbol1.clickListener = { clickListener.letterOrSymbolClick(it) }

            binding.colonWijesekara.clickListener = {
                if (symbolTypographyActive) clickListener.letterOrSymbolClick(it)
                else clickListener.specialClick(it)
            }

            binding.comma.clickListener = { clickListener.specialClick(it) }
            binding.commaWijesekara.clickListener = { clickListener.specialClick(it) }
            binding.dot.clickListener = { clickListener.specialClick(it) }


            if (binding.space.tag == null || binding.space.tag.toString().isEmpty()) {
                binding.space.tag = " "
            }
            binding.space.setOnClickListener { v ->
                val tagStr = (v.tag as? String)?.takeIf { it.isNotEmpty() } ?: " "
                clickListener.specialClick(tagStr)
            }
            binding.space.setOnLongClickListener {
                clickListener.functionClick(Function.IME)
                true
            }

            binding.lang.setOnClickListener { clickListener.functionClick(Function.LANG) }
            // Use Android's normal click/long-click dispatch on this key only.
            // KeyboardButton's fast ACTION_DOWN handler remains unchanged for typing keys.
            binding.panel.setOnTouchListener(null)
            binding.panel.setOnClickListener { clickListener.functionClick(Function.PANEL) }
            binding.panel.setOnLongClickListener {
                toggleEmojiView(true)
                true
            }
            binding.panel.contentDescription = "Numbers and symbols. Hold for emoji"

            val fastTouchListener = View.OnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        v.isPressed = true
                        when (v.id) {
                            R.id.action -> clickListener.functionClick(Function.ACTION)
                        }
                        true
                    }

                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.isPressed = false
                        true
                    }

                    else -> false
                }
            }

            binding.shift.setOnClickListener { clickListener.functionClick(Function.SHIFT) }
            binding.action.setOnTouchListener(fastTouchListener)

            val backspaceTouchListener = View.OnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        if (v === binding.backspace) v.isPressed = true
                        else v.background = AppCompatResources.getDrawable(
                            contextThemeWrapper,
                            R.drawable.key_background_pressed
                        )
                        clickListener.functionClick(Function.BACKSPACE)
                        lastBackspaceDownTime = System.currentTimeMillis()
                        v.performClick()
                        stopBackspaceRepeat()
                        // Editor operations and view updates must run on Android's main thread.
                        backspaceRepeaterJob =
                            backspaceRepeater.launchIn(CoroutineScope(Dispatchers.Main.immediate))
                    }

                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (v === binding.backspace) v.isPressed = false
                        else v.background = AppCompatResources.getDrawable(
                            contextThemeWrapper,
                            R.drawable.key_background
                        )
                        stopBackspaceRepeat()
                    }
                }
                true
            }

            binding.backspace.setOnTouchListener(backspaceTouchListener)
            binding.emojiView.btnBackspace.setOnTouchListener(backspaceTouchListener)

            // Full-width emoji face, with a dedicated category strip and action row.
            applySharedPanelHeight()
            binding.emojiView.emojiBottomBar.layoutParams.height = dpEmoji(48)
            val emojiCategories = binding.emojiView.emojiCategories
            val emojiGrid = binding.emojiView.emojiGrid
            emojiAdapter = EmojiAdapter(contextThemeWrapper, clickListener, darkTheme, emptyList(), textSize)
            emojiGrid.layoutManager = GridLayoutManager(context, 7)
            emojiGrid.adapter = emojiAdapter
            emojiGrid.itemAnimator = null

            val categoryIcons = listOf(R.drawable.emoji_cat_recent, R.drawable.ic_emoji,
                R.drawable.emoji_cat_people, R.drawable.emoji_cat_nature,
                R.drawable.emoji_cat_travel, R.drawable.emoji_cat_symbols,
                R.drawable.emoji_cat_food, R.drawable.emoji_cat_activity,
                R.drawable.emoji_cat_objects, R.drawable.emoji_cat_flags,
                R.drawable.emoji_cat_faces)
            for ((index, category) in EmojiData.categories.withIndex()) {
                val categoryView = ImageView(contextThemeWrapper)
                categoryView.setImageResource(categoryIcons[index])
                categoryView.scaleType = ImageView.ScaleType.CENTER_INSIDE
                categoryView.setPadding(dpEmoji(8), dpEmoji(8), dpEmoji(8), dpEmoji(8))
                categoryView.layoutParams = LayoutParams(dpEmoji(36), LayoutParams.MATCH_PARENT)
                categoryView.contentDescription = category
                categoryView.setOnClickListener { selectEmojiCategory(index) }
                emojiCategories.addView(categoryView)
            }
            selectEmojiCategory(0)
            binding.btnEmoji.setOnClickListener { toggleEmojiView(binding.emojiView.root.visibility != VISIBLE) }
            binding.emojiView.btnAbc.setOnClickListener { toggleEmojiView(false) }
            binding.emojiView.emojiClose.setOnClickListener { toggleEmojiView(false) }
            binding.emojiView.emojiPrevious.setOnClickListener { selectEmojiCategory(emojiCategoryIndex - 1) }
            binding.emojiView.emojiNext.setOnClickListener { selectEmojiCategory(emojiCategoryIndex + 1) }
            binding.emojiView.emojiHome.setOnClickListener { selectEmojiCategory(1) }
            binding.emojiView.emojiSearch.setOnClickListener { showEmojiKeywordMenu(it) }

            // Clipboard Logic


            val localClipboardAdapter = ClipboardAdapter(
                onItemClick = { item ->
                    if (clickListener.canAccessClipboardHistory() && ClipboardHistoryManager.getItems(context).any { it.id == item.id }) {
                        clickListener.pasteLiteral(item.text)
                        toggleClipboardView(false)
                    } else refreshClipboardList()
                },
                onPinClick = { item ->
                    if (clickListener.canAccessClipboardHistory()) ClipboardHistoryManager.togglePin(context, item.id)
                    refreshClipboardList()
                },
                onDeleteClick = { item ->
                    if (clickListener.canAccessClipboardHistory()) ClipboardHistoryManager.deleteItem(context, item.id)
                    clickListener.onClipboardHistoryChanged()
                    refreshClipboardList()
                }
            )
            clipboardAdapter = localClipboardAdapter

            binding.clipboardView.clipboardRecycler.layoutManager = GridLayoutManager(context, 2)
            binding.clipboardView.clipboardRecycler.adapter = localClipboardAdapter

            binding.btnTargetLanguage.setOnClickListener {
                toggleTargetLanguageView(binding.targetLanguageView.root.visibility != VISIBLE)
            }
            binding.targetLanguageView.closeTargetLanguage.setOnClickListener { toggleTargetLanguageView(false) }
            binding.btnClipboard.setOnClickListener { toggleClipboardView(binding.clipboardView.root.visibility != VISIBLE) }
            binding.clipboardView.btnCloseClipboard.setOnClickListener { toggleClipboardView(false) }

            binding.clipboardView.switchClipboardToggle.setOnCheckedChangeListener { _, isChecked ->
                if (!clickListener.canAccessClipboardHistory()) return@setOnCheckedChangeListener
                ClipboardHistoryManager.setEnabled(context, isChecked)
                clickListener.onClipboardHistoryChanged()
                refreshClipboardList()
            }

            binding.clipboardView.btnClearAll.setOnClickListener {
                if (!clickListener.canAccessClipboardHistory()) return@setOnClickListener
                ClipboardHistoryManager.clearAll(context)
                clickListener.onClipboardHistoryChanged()
                refreshClipboardList()
            }

            // Numpad Setup


            val numButtons = listOf(
                binding.numpadView.num1, binding.numpadView.num2, binding.numpadView.num3,
                binding.numpadView.num4, binding.numpadView.num5, binding.numpadView.num6,
                binding.numpadView.num7, binding.numpadView.num8, binding.numpadView.num9,
                binding.numpadView.num0, binding.numpadView.numDot, binding.numpadView.numComma,
                binding.numpadView.numPlus, binding.numpadView.numMinus
            )

            for (btn in numButtons) {
                btn.clickListener = { tag ->
                    clickListener.numberClick(tag)
                }
            }

            binding.numpadView.numBackspace.setOnTouchListener(backspaceTouchListener)
            binding.numpadView.numAbc.setOnClickListener { toggleNumpadView(false) }
            binding.numpadView.numAction.setOnClickListener { clickListener.functionClick(Function.ACTION) }
        } catch (t: Throwable) {
            Log.e("KeyboardView", "Error during KeyboardView init configuration", t)

        }

        // Programmatic creation of suggestion TextViews removed - relies on XML include.
    }

    // Reuse existing key touch targets; only the face, labels and geometry change.
    fun configureReferenceFace(layout: KeyboardLayout, symbols: Boolean, second: Boolean) {
        englishLetterFace = layout == KeyboardLayout.ENGLISH && !symbols
        val face = Triple(layout, symbols, second)
        if (lastFace == face) return
        lastFace = face
        val english = layout == KeyboardLayout.ENGLISH
        binding.toolbarEn.isSelected = english
        binding.toolbarSi.isSelected = !english
        for (button in listOf(binding.toolbarEn, binding.toolbarSi)) {
            button.setTextColor(if (button.isSelected) 0xFFADD5FF.toInt() else 0xFFE1E7EA.toInt())
            button.alpha = 1f
        }
        val wijesekara = layout == KeyboardLayout.WIJESEKARA && !symbols
        binding.blank1.visibility = if (symbols) GONE else VISIBLE
        binding.blank2.visibility = if (symbols) GONE else VISIBLE
        binding.colonWijesekara.visibility = if (symbols || wijesekara) VISIBLE else GONE
        binding.colonWijesekara.background = AppCompatResources.getDrawable(
            binding.root.context, R.drawable.fox_flat_letter_key)
        binding.lang.visibility = if (symbols) GONE else VISIBLE
        if (!symbols && layout == KeyboardLayout.ENGLISH) {
            binding.lang.setImageResource(R.drawable.fox_reference_globe)
        } else if (!symbols) {
            binding.lang.setImageResource(R.drawable.ic_lang_si)
        }
        binding.symbol1.visibility = GONE
        binding.comma.visibility = if (wijesekara) GONE else VISIBLE
        binding.commaWijesekara.visibility = if (wijesekara) VISIBLE else GONE
        binding.panel.text = "?123"
        binding.panel.textSize = 15f
        binding.dot.text = if (symbols && second) "..." else "."
        binding.space.text = if (symbols) "" else if (layout == KeyboardLayout.ENGLISH) "English" else "සිංහල"
        val lp = binding.space.layoutParams as LinearLayout.LayoutParams
        lp.weight = if (symbols) 4f else 3.2f
        binding.space.layoutParams = lp
        binding.space.contentDescription = "Space"
        // Keep only the spacebar and action circle filled. Full touch targets remain.
        for (key in listOf(binding.panel, binding.lang, binding.comma, binding.commaWijesekara,
            binding.dot, binding.shift, binding.backspace, binding.symbol1)) {
            key.background = AppCompatResources.getDrawable(binding.root.context, R.drawable.fox_flat_letter_key)
            key.backgroundTintList = null
        }
        val dp = resources.displayMetrics.density
        val iconPadding = (8 * dp).toInt()
        binding.shift.setPadding(iconPadding, iconPadding, iconPadding, iconPadding)
        binding.backspace.setPadding(iconPadding, iconPadding, iconPadding, iconPadding)
        binding.shift.scaleType = ImageView.ScaleType.CENTER_INSIDE
        binding.backspace.scaleType = ImageView.ScaleType.CENTER_INSIDE
        binding.action.backgroundTintList = null
        binding.action.background = AppCompatResources.getDrawable(binding.root.context, R.drawable.fox_reference_action)
        binding.space.backgroundTintList = null
        binding.space.background = AppCompatResources.getDrawable(binding.root.context, R.drawable.fox_compact_space)
        binding.keyboardRows.requestLayout()
    }

    fun setReferenceSymbols(second: Boolean) {
        val top = if (second) listOf("~", "±", "×", "÷", "•", "°", "`", "´", "{", "}")
            else listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val middle = if (second) listOf("©", "£", "€", "^", "®", "¥", "_", "+", "[", "]")
            else listOf("@", "#", "$", "%", "&", "*", "-", "=", "(", ")")
        val bottom = if (second) listOf("¡", "<", ">", "¢", "|", "\\", "¿")
            else listOf("!", "\"", "'", ":", ";", "/", "?")
        val keys = ("qwertyuiop" + "asdfghjkl" + "zxcvbnm").map { it.toString() }
        setLetterKeys(keys.zip(top + middle.take(9) + bottom).toMap())
        binding.colonWijesekara.text = middle.last()
    }

    fun setLetterKeys(keySet: Map<String, String>) {
        if (lastLetterKeys == keySet) { applyLetterTypography(); return }
        lastLetterKeys = keySet.toMap()
        if (binding.lA.text?.toString() != keySet["a"]) binding.lA.text = keySet["a"]
        if (binding.lB.text?.toString() != keySet["b"]) binding.lB.text = keySet["b"]
        if (binding.lC.text?.toString() != keySet["c"]) binding.lC.text = keySet["c"]
        if (binding.lD.text?.toString() != keySet["d"]) binding.lD.text = keySet["d"]
        if (binding.lE.text?.toString() != keySet["e"]) binding.lE.text = keySet["e"]
        if (binding.lF.text?.toString() != keySet["f"]) binding.lF.text = keySet["f"]
        if (binding.lG.text?.toString() != keySet["g"]) binding.lG.text = keySet["g"]
        if (binding.lH.text?.toString() != keySet["h"]) binding.lH.text = keySet["h"]
        if (binding.lI.text?.toString() != keySet["i"]) binding.lI.text = keySet["i"]
        if (binding.lJ.text?.toString() != keySet["j"]) binding.lJ.text = keySet["j"]
        if (binding.lK.text?.toString() != keySet["k"]) binding.lK.text = keySet["k"]
        if (binding.lL.text?.toString() != keySet["l"]) binding.lL.text = keySet["l"]
        if (binding.lM.text?.toString() != keySet["m"]) binding.lM.text = keySet["m"]
        if (binding.lN.text?.toString() != keySet["n"]) binding.lN.text = keySet["n"]
        if (binding.lO.text?.toString() != keySet["o"]) binding.lO.text = keySet["o"]
        if (binding.lP.text?.toString() != keySet["p"]) binding.lP.text = keySet["p"]
        if (binding.lQ.text?.toString() != keySet["q"]) binding.lQ.text = keySet["q"]
        if (binding.lR.text?.toString() != keySet["r"]) binding.lR.text = keySet["r"]
        if (binding.lS.text?.toString() != keySet["s"]) binding.lS.text = keySet["s"]
        if (binding.lT.text?.toString() != keySet["t"]) binding.lT.text = keySet["t"]
        if (binding.lU.text?.toString() != keySet["u"]) binding.lU.text = keySet["u"]
        if (binding.lV.text?.toString() != keySet["v"]) binding.lV.text = keySet["v"]
        if (binding.lW.text?.toString() != keySet["w"]) binding.lW.text = keySet["w"]
        if (binding.lX.text?.toString() != keySet["x"]) binding.lX.text = keySet["x"]
        if (binding.lY.text?.toString() != keySet["y"]) binding.lY.text = keySet["y"]
        if (binding.lZ.text?.toString() != keySet["z"]) binding.lZ.text = keySet["z"]
        applyLetterTypography()
    }

    fun setSecondaryLabels(secondaryLabels: Map<String, String>?) {
        binding.lA.setSecondaryLabel(secondaryLabels?.get("a"))
        binding.lB.setSecondaryLabel(secondaryLabels?.get("b"))
        binding.lC.setSecondaryLabel(secondaryLabels?.get("c"))
        binding.lD.setSecondaryLabel(secondaryLabels?.get("d"))
        binding.lE.setSecondaryLabel(secondaryLabels?.get("e"))
        binding.lF.setSecondaryLabel(secondaryLabels?.get("f"))
        binding.lG.setSecondaryLabel(secondaryLabels?.get("g"))
        binding.lH.setSecondaryLabel(secondaryLabels?.get("h"))
        binding.lI.setSecondaryLabel(secondaryLabels?.get("i"))
        binding.lJ.setSecondaryLabel(secondaryLabels?.get("j"))
        binding.lK.setSecondaryLabel(secondaryLabels?.get("k"))
        binding.lL.setSecondaryLabel(secondaryLabels?.get("l"))
        binding.lM.setSecondaryLabel(secondaryLabels?.get("m"))
        binding.lN.setSecondaryLabel(secondaryLabels?.get("n"))
        binding.lO.setSecondaryLabel(secondaryLabels?.get("o"))
        binding.lP.setSecondaryLabel(secondaryLabels?.get("p"))
        binding.lQ.setSecondaryLabel(secondaryLabels?.get("q"))
        binding.lR.setSecondaryLabel(secondaryLabels?.get("r"))
        binding.lS.setSecondaryLabel(secondaryLabels?.get("s"))
        binding.lT.setSecondaryLabel(secondaryLabels?.get("t"))
        binding.lU.setSecondaryLabel(secondaryLabels?.get("u"))
        binding.lV.setSecondaryLabel(secondaryLabels?.get("v"))
        binding.lW.setSecondaryLabel(secondaryLabels?.get("w"))
        binding.lX.setSecondaryLabel(secondaryLabels?.get("x"))
        binding.lY.setSecondaryLabel(secondaryLabels?.get("y"))
        binding.lZ.setSecondaryLabel(secondaryLabels?.get("z"))
    }

    // Keep the complete keyboard body at exactly four normal row heights.
    // Letters have four visible rows. Symbols (and Wijesekara) have five,
    // so divide the SAME available height among their five touch rows.
    // At very small user-selected heights, a five-row layout necessarily has
    // shorter touch targets; never increase the overall IME height to compensate.
    private fun applyCompactKeyMetrics() {
        if (!::binding.isInitialized) return
        val numberRowVisible = binding.keyRow1.visibility == View.VISIBLE
        if (numberRowVisible) {
            val totalHeight = rowHeight * 4
            val compactRowHeight = (totalHeight / 5).coerceAtLeast(1)
            binding.keyRow1.layoutParams.height = compactRowHeight
            for (row in listOf(binding.keyRow2, binding.keyRow3, binding.keyRow4)) {
                row.layoutParams.height = compactRowHeight
            }
            // Give the integer-rounding remainder to the bottom action row.
            binding.keyRow5.layoutParams.height = totalHeight - compactRowHeight * 4
        } else {
            // The invisible number row is excluded from measurement.
            binding.keyRow1.layoutParams.height = (rowHeight * 4 / 5).coerceAtLeast(1)
            for (row in listOf(binding.keyRow2, binding.keyRow3, binding.keyRow4)) {
                row.layoutParams.height = rowHeight
            }
            binding.keyRow5.layoutParams.height = rowHeight
        }
        val numberSize = (textSize * 0.70f).coerceIn(17f, 24f)
        for (key in binding.keyRow1.children) {
            if (key is KeyboardButton) key.textSize = numberSize
        }
        applyLetterTypography()
    }

    private fun applyLetterTypography() {
        if (!::binding.isInitialized) return
        val letterSize = textSize.toFloat()
        for (row in listOf(binding.keyRow2, binding.keyRow3, binding.keyRow4)) {
            for (key in row.children) {
                if (key is KeyboardButton) {
                    val label = key.text?.toString().orEmpty()
                    val uppercaseEnglish = englishLetterFace && label.length == 1 && label[0] in 'A'..'Z'
                    val targetSp = if (uppercaseEnglish) letterSize * 0.88f else letterSize
                    val targetPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, targetSp, resources.displayMetrics)
                    if (kotlin.math.abs(key.textSize - targetPx) > 0.1f) key.textSize = targetSp
                }
            }
        }
    }

    fun setSymbolTypography(active: Boolean) {
        if (!::binding.isInitialized || symbolTypographyActive == active) return
        symbolTypographyActive = active
        applyCompactKeyMetrics()
        binding.keyboardRows.requestLayout()
    }

    /** Number row is visible in Symbols and Wijesekara layouts. */
    fun setNumberRowVisible(visible: Boolean) {
        val wanted = if (visible) View.VISIBLE else View.GONE
        if (binding.keyRow1.visibility != wanted) {
            binding.keyRow1.visibility = wanted
            // updateKeyboard toggles the symbols flag before the number-row
            // visibility. Rebalance AFTER the visibility change, too.
            applyCompactKeyMetrics()
            binding.keyboardRows.requestLayout()
        }
    }

    fun setNumberKeys(keyLabels: Map<String, String>) {
        binding.n1.text = keyLabels["1"]
        binding.n2.text = keyLabels["2"]
        binding.n3.text = keyLabels["3"]
        binding.n4.text = keyLabels["4"]
        binding.n5.text = keyLabels["5"]
        binding.n6.text = keyLabels["6"]
        binding.n7.text = keyLabels["7"]
        binding.n8.text = keyLabels["8"]
        binding.n9.text = keyLabels["9"]
        binding.n0.text = keyLabels["0"]
    }

    fun setSpecialKeys(keyLabels: Map<String, String>) {
        keyLabels[";"]?.let { binding.colonWijesekara.text = it }
        keyLabels[","]?.let { binding.commaWijesekara.text = it }
        keyLabels["."]?.let { binding.dot.text = it }
    }

    fun setLangIndicator(text: String) {

    }

    fun setLangIndicatorIcon(iconResId: Int) {
        binding.lang.setImageResource(iconResId)
    }

    fun updateDimensions(newRowHeight: Int, newTextSize: Int) {
        if (!::binding.isInitialized) return
        if (rowHeight == newRowHeight && textSize == newTextSize) return
        this.rowHeight = newRowHeight
        this.textSize = newTextSize

        binding.keyRow1.layoutParams.height = newRowHeight
        binding.keyRow2.layoutParams.height = newRowHeight
        binding.keyRow3.layoutParams.height = newRowHeight
        binding.keyRow4.layoutParams.height = newRowHeight
        binding.keyRow5.layoutParams.height = newRowHeight

        binding.keyRow1.requestLayout()
        binding.keyRow2.requestLayout()
        binding.keyRow3.requestLayout()
        binding.keyRow4.requestLayout()
        binding.keyRow5.requestLayout()

        for (row in binding.keyboardRows.children) {
            if (row is LinearLayout) {
                for (button in row.children) {
                    if (button is KeyboardButton) {
                        button.textSize = newTextSize.toFloat()
                        button.requestLayout()
                        button.invalidate()
                    }
                }
            }
        }
        // updateDimensions runs when IME reopens; preserve compact symbol geometry.
        applyCompactKeyMetrics()

        val density = resources.displayMetrics.density
        val targetIconSize = newTextSize * density
        val padding = max(0, ((newRowHeight - targetIconSize) / 2).toInt())
        enlargeEmojiDeleteIcon()

        applySharedPanelHeight()
        binding.emojiView.emojiBottomBar.layoutParams.height = dpEmoji(48)

        for (row in binding.numpadView.numpadRoot.children) {
            if (row is LinearLayout) {
                for (button in row.children) {
                    if (button is KeyboardButton) {
                        button.textSize = (newTextSize * 0.9f).coerceIn(18f, 32f)
                        button.requestLayout()
                        button.invalidate()
                    }
                }
            }
        }

        binding.keyboardRows.requestLayout()
        binding.root.requestLayout()
        requestLayout()
        invalidate()
    }

    private fun applySharedPanelHeight() {
        val height = rowHeight * 4 + if (binding.emojiView.root.visibility == VISIBLE) dpEmoji(40) else 0
        var changed = false
        if (binding.keyboardBody.layoutParams.height != height) {
            binding.keyboardBody.layoutParams.height = height
            changed = true
        }
        for (face in listOf(binding.keyboardRows, binding.emojiView.root, binding.clipboardView.root, binding.numpadView.root, binding.targetLanguageView.root)) {
            if (face.layoutParams.height != android.view.ViewGroup.LayoutParams.MATCH_PARENT) {
                face.layoutParams.height = android.view.ViewGroup.LayoutParams.MATCH_PARENT
                face.requestLayout()
                changed = true
            }
        }
        if (changed) binding.keyboardBody.requestLayout()
    }

    private fun showToolbarButtons() {
        binding.suggestionContainer.root.visibility = INVISIBLE
        binding.toolbarButtons.visibility = VISIBLE
    }

    private fun syncPanelChrome() {
        val emojiOpen = binding.emojiView.root.visibility == VISIBLE
        binding.topBar.visibility = if (emojiOpen) GONE else VISIBLE
        showToolbarButtons()
        applySharedPanelHeight()
    }

    var isNumpadMode = false
        private set

    /** Remove visible history and stop refresh work when leaving the editor. */
    fun clearClipboardPresentation() {
        if (!::binding.isInitialized) return
        removeCallbacks(clipboardRefresh)
        binding.clipboardView.clipboardRecycler.visibility = GONE
        clipboardAdapter?.submitList(emptyList())
        if (binding.clipboardView.root.visibility == VISIBLE) toggleClipboardView(false)
    }

    fun refreshClipboardList() {
        if (!::binding.isInitialized) return
        if (!clickListener.canAccessClipboardHistory()) {
            clearClipboardPresentation()
            return
        }
        val isEnabled = ClipboardHistoryManager.isEnabled(context)
        binding.clipboardView.switchClipboardToggle.isChecked = isEnabled
        val items = ClipboardHistoryManager.getItems(context)

        if (items.isEmpty() || !isEnabled) {
            binding.clipboardView.tvEmptyClipboard.visibility = VISIBLE
            binding.clipboardView.tvEmptyClipboard.text = if (!isEnabled) {
                "Clipboard history is paused."
            } else {
                "Copied text will show up here"
            }
            clipboardAdapter?.submitList(emptyList())
            binding.clipboardView.clipboardRecycler.visibility = GONE
        } else {
            binding.clipboardView.tvEmptyClipboard.visibility = GONE
            binding.clipboardView.clipboardRecycler.visibility = VISIBLE
            clipboardAdapter?.submitList(items)
        }
    }

    fun toggleNumpadView(visible: Boolean) {
        if (!::binding.isInitialized) return
        hideTargetLanguageFace()
        removeCallbacks(clipboardRefresh)
        isNumpadMode = visible
        if (visible) {
            binding.keyboardRows.visibility = GONE
            binding.emojiView.root.visibility = GONE
            binding.clipboardView.root.visibility = GONE
            binding.numpadView.root.visibility = VISIBLE
            binding.btnEmoji.setImageResource(R.drawable.fox_toolbar_emoji)
            binding.btnClipboard.setImageResource(R.drawable.fox_toolbar_clipboard)
        } else {
            binding.numpadView.root.visibility = GONE
            binding.keyboardRows.visibility = VISIBLE
            binding.emojiView.root.visibility = GONE
            binding.clipboardView.root.visibility = GONE
            binding.btnEmoji.setImageResource(R.drawable.fox_toolbar_emoji)
            binding.btnClipboard.setImageResource(R.drawable.fox_toolbar_clipboard)
        }
        syncPanelChrome()
    }

    private fun dpEmoji(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun showEmojiItems(items: List<String>, emptyMessage: String = "No recent emojis yet") {
        emojiAdapter.updateEmojis(items)
        binding.emojiView.emojiGrid.scrollToPosition(0)
        binding.emojiView.emojiEmpty.text = emptyMessage
        binding.emojiView.emojiEmpty.visibility = if (items.isEmpty()) VISIBLE else GONE
    }

    private fun selectEmojiCategory(index: Int) {
        emojiCategoryIndex = (index + EmojiData.categories.size) % EmojiData.categories.size
        emojiSearchActive = false
        val category = EmojiData.categories[emojiCategoryIndex]
        for ((i, child) in binding.emojiView.emojiCategories.children.withIndex()) {
            child.isSelected = i == emojiCategoryIndex
            child.background = if (child.isSelected)
                AppCompatResources.getDrawable(context, R.drawable.emoji_selected) else null
        }
        val selected = binding.emojiView.emojiCategories.getChildAt(emojiCategoryIndex)
        binding.emojiView.emojiCategoriesScroll.post {
            binding.emojiView.emojiCategoriesScroll.smoothScrollTo(
                (selected.left - dpEmoji(36)).coerceAtLeast(0), 0)
        }
        binding.emojiView.emojiSearch.isSelected = false
        binding.emojiView.emojiSearch.background = null
        showEmojiItems(EmojiData.emojis[category].orEmpty())
    }

    private fun showEmojiKeywordMenu(anchor: View) {
        // Offline search shortcuts: no input is sent to a remote service.
        val popup = android.widget.PopupMenu(context, anchor)
        val groups = EmojiData.keywordGroups
        groups.keys.forEachIndexed { index, label -> popup.menu.add(0, index, index, label) }
        popup.setOnMenuItemClickListener { item ->
            val label = groups.keys.elementAt(item.itemId)
            emojiSearchActive = true
            for (child in binding.emojiView.emojiCategories.children) {
                child.isSelected = false
                child.background = null
            }
            anchor.isSelected = true
            anchor.background = AppCompatResources.getDrawable(context, R.drawable.emoji_selected)
            showEmojiItems(groups[label].orEmpty(), "No matching emojis")
            true
        }
        popup.show()
    }

    fun toggleEmojiView(visible: Boolean) {
        if (!::binding.isInitialized) return
        if (visible) {
            hideTargetLanguageFace()
            removeCallbacks(clipboardRefresh)
            binding.keyboardRows.visibility = GONE
            binding.numpadView.root.visibility = GONE
            binding.clipboardView.root.visibility = GONE
            binding.emojiView.root.visibility = VISIBLE
            binding.btnEmoji.setImageResource(R.drawable.ic_keyboard_arrow_left)
            binding.btnClipboard.setImageResource(R.drawable.fox_toolbar_clipboard)
            if (!emojiSearchActive) {
                val category = if (EmojiData.emojis["Recent"].isNullOrEmpty()) 1 else 0
                selectEmojiCategory(category)
            }
        } else {
            binding.emojiView.root.visibility = GONE
            emojiSearchActive = false
            binding.btnEmoji.setImageResource(R.drawable.fox_toolbar_emoji)
            if (isNumpadMode) {
                binding.numpadView.root.visibility = VISIBLE
                binding.keyboardRows.visibility = GONE
            } else {
                binding.keyboardRows.visibility = VISIBLE
                binding.numpadView.root.visibility = GONE
            }
        }
        syncPanelChrome()
    }

    private val clipboardRefresh = object : Runnable {
        override fun run() {
            if (::binding.isInitialized && isAttachedToWindow && binding.clipboardView.root.visibility == VISIBLE) {
                refreshClipboardList()
                if (binding.clipboardView.root.visibility == VISIBLE && clickListener.canAccessClipboardHistory())
                    postDelayed(this, 30_000L)
            }
        }
    }

    fun toggleClipboardView(visible: Boolean) {
        if (!::binding.isInitialized) return
        if (visible && !clickListener.canAccessClipboardHistory()) {
            clearClipboardPresentation()
            return
        }
        if (visible) {
            hideTargetLanguageFace()
            binding.keyboardRows.visibility = GONE
            binding.numpadView.root.visibility = GONE
            binding.emojiView.root.visibility = GONE
            binding.clipboardView.root.visibility = VISIBLE
            binding.btnClipboard.setImageResource(R.drawable.ic_keyboard_arrow_left)
            binding.btnEmoji.setImageResource(R.drawable.fox_toolbar_emoji)
            refreshClipboardList()
            removeCallbacks(clipboardRefresh)
            postDelayed(clipboardRefresh, 30_000L)
        } else {
            removeCallbacks(clipboardRefresh)
            binding.clipboardView.root.visibility = GONE
            binding.btnClipboard.setImageResource(R.drawable.fox_toolbar_clipboard)
            if (isNumpadMode) {
                binding.numpadView.root.visibility = VISIBLE
                binding.keyboardRows.visibility = GONE
            } else {
                binding.keyboardRows.visibility = VISIBLE
                binding.numpadView.root.visibility = GONE
            }
        }
        syncPanelChrome()
    }

    private fun enlargeEmojiDeleteIcon() {
        val padding = dpEmoji(6)
        binding.emojiView.btnBackspace.scaleType = ImageView.ScaleType.FIT_CENTER
        binding.emojiView.btnBackspace.setPadding(padding, padding, padding, padding)
    }

    private fun hideTargetLanguageFace() {
        binding.targetLanguageView.root.visibility = GONE
        binding.btnTargetLanguage.setImageResource(R.drawable.fox_toolbar_language)
    }

    fun closeTargetLanguagePanel() {
        if (::binding.isInitialized && binding.targetLanguageView.root.visibility == VISIBLE)
            toggleTargetLanguageView(false)
    }

    private fun toggleTargetLanguageView(visible: Boolean) {
        if (!::binding.isInitialized) return
        if (visible) {
            removeCallbacks(clipboardRefresh)
            binding.keyboardRows.visibility = GONE
            binding.emojiView.root.visibility = GONE
            binding.clipboardView.root.visibility = GONE
            binding.numpadView.root.visibility = GONE
            binding.btnEmoji.setImageResource(R.drawable.fox_toolbar_emoji)
            binding.btnClipboard.setImageResource(R.drawable.fox_toolbar_clipboard)
            val selected = FoxTargetLanguage.selected(context)
            val grid = binding.targetLanguageView.targetLanguageGrid
            // Nothing is inflated or bound until the user opens the local picker.
            val adapter = targetLanguageAdapter ?: FoxLanguageGridAdapter(selected) { target ->
                FoxTargetLanguage.select(context, target)
                toggleTargetLanguageView(false)
            }.also {
                targetLanguageAdapter = it
                grid.layoutManager = GridLayoutManager(context, 2)
                grid.setHasFixedSize(true)
                grid.itemAnimator = null
                grid.adapter = it
            }
            adapter.updateSelection(selected)
            binding.targetLanguageView.targetLanguageHeading.text = "Translation language · ${adapter.itemCount}"
            binding.targetLanguageView.root.visibility = VISIBLE
            grid.scrollToPosition(selected.ordinal)
            binding.btnTargetLanguage.setImageResource(R.drawable.ic_keyboard_arrow_left)
        } else {
            hideTargetLanguageFace()
            binding.keyboardRows.visibility = if (isNumpadMode) GONE else VISIBLE
            binding.numpadView.root.visibility = if (isNumpadMode) VISIBLE else GONE
        }
        syncPanelChrome()
    }

    // Expose top bar and suggestion views for IME to control
    val topBarView: LinearLayout get() = binding.topBar
    val toolbarButtonsView: View get() = binding.toolbarButtons
    val toolbarAppView: View get() = binding.toolbarApp
    val toolbarEnglishView: View get() = binding.toolbarEn
    val toolbarSinhalaView: View get() = binding.toolbarSi
    fun isLetterFaceVisible(): Boolean = ::binding.isInitialized && binding.keyboardRows.visibility == VISIBLE
    val emojiButtonView: ImageView get() = binding.btnEmoji
    val voiceButtonView: ImageView get() = binding.btnVoice
    val voiceContainerView: View get() = binding.voiceContainer
    val voiceBadgeView: TextView get() = binding.voiceLangBadge
    private var foxMicAnimation: AnimatorSet? = null
    private var foxMicVisualActive = false

    fun updateVoiceLanguageBadge(label: String, languageName: String) {
        binding.voiceLangBadge.text = label
        binding.voiceLangBadge.contentDescription = "Voice language: $languageName."
        binding.voiceContainer.contentDescription =
            "Voice typing ($languageName). Tap to start or stop; long press to select language."
    }

    // Only visual feedback; speech recognition and text handling stay in the service.
    fun setVoiceListening(listening: Boolean) {
        if (foxMicVisualActive == listening) return
        foxMicVisualActive = listening
        foxMicAnimation?.cancel()
        foxMicAnimation = null
        val mic = binding.btnVoice
        val ring = binding.voicePulseRing
        mic.scaleX = 1f
        mic.scaleY = 1f
        mic.alpha = 1f
        mic.clearColorFilter()
        ring.visibility = View.GONE
        ring.scaleX = 1f
        ring.scaleY = 1f
        ring.alpha = 1f
        if (!listening) return

        ring.visibility = View.VISIBLE
        val micX = ObjectAnimator.ofFloat(mic, View.SCALE_X, 1f, 1.18f, 1f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
        }
        val micY = ObjectAnimator.ofFloat(mic, View.SCALE_Y, 1f, 1.18f, 1f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
        }
        val ringX = ObjectAnimator.ofFloat(ring, View.SCALE_X, 0.84f, 1.18f, 0.84f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
        }
        val ringY = ObjectAnimator.ofFloat(ring, View.SCALE_Y, 0.84f, 1.18f, 0.84f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
        }
        val ringAlpha = ObjectAnimator.ofFloat(ring, View.ALPHA, 0.35f, 1f, 0.35f).apply {
            duration = 900L
            repeatCount = ValueAnimator.INFINITE
        }
        // Cyan -> purple -> pink -> mint -> cyan; no GIF or external library.
        val micColor = ValueAnimator.ofArgb(
            Color.rgb(62, 213, 244),
            Color.rgb(169, 106, 255),
            Color.rgb(255, 112, 179),
            Color.rgb(55, 235, 172),
            Color.rgb(62, 213, 244)
        ).apply {
            duration = 3200L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { mic.setColorFilter(it.animatedValue as Int) }
        }
        foxMicAnimation = AnimatorSet().apply {
            playTogether(micX, micY, ringX, ringY, ringAlpha, micColor)
            start()
        }
    }

    override fun onDetachedFromWindow() {
        stopBackspaceRepeat()
        removeCallbacks(clipboardRefresh)
        setVoiceListening(false)
        super.onDetachedFromWindow()
    }

    val clipboardButtonView: ImageView get() = binding.btnClipboard
    val numpadActionView: ImageView get() = binding.numpadView.numAction
    // suggestionContainer in the binding is a generated binding object; use its root view when a View is expected
    val suggestionContainerView: View get() = binding.suggestionContainer.root
    fun getSuggestionTextViews(): List<TextView> {
        val list = ArrayList<TextView>()
        // Use the root view of the suggestion container binding to access children
        val suggestionContainerRoot = binding.suggestionContainer.root.findViewById<ViewGroup>(R.id.fox_suggestion_words)

        if (suggestionContainerRoot is ViewGroup) {
            // Iterate children and check tag to ensure correct order (0, 1, 2)
            for (child in suggestionContainerRoot.children) {
                if (child is TextView && child.tag?.toString()?.startsWith("suggest_") == true) {
                    list.add(child)
                }
            }
            // Sort the list based on the numeric part of the tag
            list.sortBy { it.tag.toString().substringAfter("_").toIntOrNull() ?: Int.MAX_VALUE }
        }
        return list
    }
}
