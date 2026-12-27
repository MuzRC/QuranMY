package com.muzrc.quranmy.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import com.muzrc.quranmy.R
import com.muzrc.quranmy.security.KidsPinSecurity
import java.util.Locale

/**
 * Pintu pengesahan keluar Mod Kanak-Kanak -> Mod Dewasa.
 * - Jika PIN 4-digit aktif: minta PIN (dengan sekatan 30s selepas 5 salah).
 * - Jika tiada PIN: minta tekan & tahan butang selama 3 saat.
 */
object KidsExitGateDialog {

    private const val HOLD_DURATION_MS = 3000L
    private const val TICK_MS = 50L

    @SuppressLint("ClickableViewAccessibility")
    fun show(
        context: Context,
        isDarkTheme: Boolean,
        pinSecurity: KidsPinSecurity,
        onUnlocked: () -> Unit,
        onCancelled: () -> Unit = {}
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_kids_exit_gate, null)
        val root = view.findViewById<LinearLayout>(R.id.dialogGateRoot)
        val ivLock = view.findViewById<ImageView>(R.id.ivGateLock)
        val tvTitle = view.findViewById<TextView>(R.id.tvGateTitle)
        val tvSubtitle = view.findViewById<TextView>(R.id.tvGateSubtitle)
        val layoutHold = view.findViewById<LinearLayout>(R.id.layoutGateHold)
        val progressHold = view.findViewById<ProgressBar>(R.id.progressGateHold)
        val btnHold = view.findViewById<TextView>(R.id.btnGateHold)
        val layoutPin = view.findViewById<LinearLayout>(R.id.layoutGatePin)
        val etPin = view.findViewById<EditText>(R.id.etGatePin)
        val tvPinError = view.findViewById<TextView>(R.id.tvGatePinError)
        val btnPinConfirm = view.findViewById<TextView>(R.id.btnGatePinConfirm)
        val btnCancel = view.findViewById<TextView>(R.id.btnGateCancel)

        // Gaya Dwi-Tema
        val primaryColor = ContextCompat.getColor(
            context, if (isDarkTheme) R.color.dark_text_primary else R.color.light_text_primary
        )
        val secondaryColor = ContextCompat.getColor(
            context, if (isDarkTheme) R.color.dark_text_secondary else R.color.light_text_secondary
        )
        val mutedColor = ContextCompat.getColor(
            context, if (isDarkTheme) R.color.dark_text_muted else R.color.light_text_muted
        )
        val accentTeal = ContextCompat.getColor(
            context, if (isDarkTheme) R.color.dark_accent_teal else R.color.light_accent_teal
        )
        val accentGold = ContextCompat.getColor(
            context, if (isDarkTheme) R.color.dark_accent_gold else R.color.light_accent_gold
        )

        root.setBackgroundResource(if (isDarkTheme) R.drawable.bg_card_dark else R.drawable.bg_card_light)
        ImageViewCompat.setImageTintList(ivLock, ColorStateList.valueOf(accentGold))
        tvTitle.setTextColor(primaryColor)
        tvSubtitle.setTextColor(secondaryColor)

        val btnOutlineRes = if (isDarkTheme) R.drawable.bg_button_outline_teal_dark else R.drawable.bg_button_outline_teal_light
        val pillRes = if (isDarkTheme) R.drawable.bg_pill_dark else R.drawable.bg_pill_light
        val inputRes = if (isDarkTheme) R.drawable.bg_input_dark else R.drawable.bg_input_light

        btnHold.setBackgroundResource(btnOutlineRes)
        btnHold.setTextColor(accentTeal)
        etPin.setBackgroundResource(inputRes)
        etPin.setTextColor(primaryColor)
        etPin.setHintTextColor(mutedColor)
        btnPinConfirm.setBackgroundResource(btnOutlineRes)
        btnPinConfirm.setTextColor(accentTeal)
        btnCancel.setBackgroundResource(pillRes)
        btnCancel.setTextColor(secondaryColor)

        val dialog = AlertDialog.Builder(context)
            .setView(view)
            .setCancelable(true)
            .create()
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val handler = Handler(Looper.getMainLooper())
        var holdStartElapsed = 0L
        var isHolding = false
        var unlocked = false

        val holdRunnable = object : Runnable {
            override fun run() {
                if (!isHolding || !dialog.isShowing) return
                val elapsed = (SystemClock.elapsedRealtime() - holdStartElapsed).coerceAtLeast(0L)
                progressHold.progress = elapsed.toInt().coerceAtMost(HOLD_DURATION_MS.toInt())
                if (elapsed >= HOLD_DURATION_MS) {
                    isHolding = false
                    unlocked = true
                    dialog.dismiss()
                    onUnlocked()
                } else {
                    val remSec = (HOLD_DURATION_MS - elapsed) / 1000.0
                    btnHold.text = String.format(Locale.US, "Tahan %.1fs lagi...", remSec)
                    handler.postDelayed(this, TICK_MS)
                }
            }
        }

        if (pinSecurity.isPinEnabled()) {
            layoutHold.visibility = View.GONE
            layoutPin.visibility = View.VISIBLE
            tvSubtitle.setText(R.string.kids_gate_pin_desc)

            val tryVerify = {
                val lockoutSec = pinSecurity.getRemainingLockoutSeconds()
                if (lockoutSec > 0) {
                    tvPinError.visibility = View.VISIBLE
                    tvPinError.text = context.getString(R.string.kids_gate_pin_lockout, lockoutSec)
                } else {
                    val code = etPin.text?.toString()?.trim().orEmpty()
                    if (!pinSecurity.isValidPinFormat(code)) {
                        tvPinError.visibility = View.VISIBLE
                        tvPinError.setText(R.string.kids_gate_pin_invalid_len)
                    } else if (pinSecurity.verifyPin(code)) {
                        unlocked = true
                        dialog.dismiss()
                        onUnlocked()
                    } else {
                        etPin.setText("")
                        val afterLockout = pinSecurity.getRemainingLockoutSeconds()
                        tvPinError.visibility = View.VISIBLE
                        if (afterLockout > 0) {
                            tvPinError.text = context.getString(R.string.kids_gate_pin_lockout, afterLockout)
                        } else {
                            tvPinError.setText(R.string.kids_gate_pin_wrong)
                        }
                    }
                }
            }

            btnPinConfirm.setOnClickListener { tryVerify() }
            etPin.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    tryVerify()
                    true
                } else {
                    false
                }
            }
        } else {
            layoutHold.visibility = View.VISIBLE
            layoutPin.visibility = View.GONE
            tvSubtitle.setText(R.string.kids_gate_hold_desc)

            btnHold.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        isHolding = true
                        holdStartElapsed = SystemClock.elapsedRealtime()
                        progressHold.progress = 0
                        handler.removeCallbacks(holdRunnable)
                        handler.post(holdRunnable)
                        true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        isHolding = false
                        handler.removeCallbacks(holdRunnable)
                        progressHold.progress = 0
                        btnHold.setText(R.string.kids_gate_hold_btn)
                        true
                    }
                    else -> false
                }
            }
        }

        btnCancel.setOnClickListener {
            dialog.cancel()
        }

        dialog.setOnDismissListener {
            isHolding = false
            handler.removeCallbacks(holdRunnable)
            if (!unlocked) {
                onCancelled()
            }
        }

        dialog.show()
    }
}
