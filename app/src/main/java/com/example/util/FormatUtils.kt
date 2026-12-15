package com.example.util

import java.util.Locale

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= 1_073_741_824L -> String.format(Locale.US, "%.2f GB", safe / 1_073_741_824.0)
            safe >= 1_048_576L -> String.format(Locale.US, "%.1f MB", safe / 1_048_576.0)
            safe >= 1024L -> String.format(Locale.US, "%.0f KB", safe / 1024.0)
            else -> "$safe B"
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        val safe = bytesPerSec.coerceAtLeast(0L)
        return when {
            safe >= 1_048_576L -> String.format(Locale.US, "%.2f MB/s", safe / 1_048_576.0)
            safe >= 1024L -> String.format(Locale.US, "%.1f KB/s", safe / 1024.0)
            else -> "$safe B/s"
        }
    }

    fun formatFrequencyMhz(freqKhz: Long?): String {
        if (freqKhz == null || freqKhz <= 0L) return "—"
        val mhz = freqKhz / 1000.0
        return if (mhz >= 1000.0) {
            String.format(Locale.US, "%.2f GHz", mhz / 1000.0)
        } else {
            String.format(Locale.US, "%.0f MHz", mhz)
        }
    }

    fun formatTemperature(tempC: Float): String {
        return String.format(Locale.US, "%.1f°C", tempC)
    }

    fun formatVoltage(mv: Int): String {
        return if (mv > 0) String.format(Locale.US, "%.2f V", mv / 1000f) else "—"
    }

    fun formatCurrentMa(ma: Float?): String {
        if (ma == null) return "—"
        return String.format(Locale.US, "%+.0f mA", ma)
    }

    fun formatDurationPersian(durationMs: Long): String {
        if (durationMs <= 0L) return "ثبت نشده"
        val totalMinutes = durationMs / 60_000L
        if (totalMinutes < 1L) return "کمتر از ۱ دقیقه"
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "$hours ساعت و $minutes دقیقه"
            hours > 0L -> "$hours ساعت"
            else -> "$minutes دقیقه"
        }
    }

    fun formatLastUsedPersian(lastUsedMs: Long): String {
        if (lastUsedMs <= 0L) return "نامشخص"
        val diff = (System.currentTimeMillis() - lastUsedMs).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 2L -> "هم‌اکنون"
            minutes < 60L -> "$minutes دقیقه پیش"
            hours < 24L -> "$hours ساعت پیش"
            else -> "$days روز پیش"
        }
    }
}
