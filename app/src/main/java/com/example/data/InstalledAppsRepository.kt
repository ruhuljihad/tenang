package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.model.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

class InstalledAppsRepository(private val context: Context) {

    private data class CachedIcons(
        val original: ImageBitmap,
        val monochrome: ImageBitmap
    )

    private val iconCache = mutableMapOf<String, CachedIcons>()

    private fun createMonochromeBitmap(source: Bitmap): ImageBitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            val matrix = ColorMatrix().apply { setSaturation(0.12f) }
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out.asImageBitmap()
    }

    suspend fun loadLaunchableApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val selfPackage = context.packageName
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        val seenPackages = HashSet<String>()
        val entries = mutableListOf<AppEntry>()

        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPackage) continue
            if (!seenPackages.add("$pkg/${activityInfo.name}")) continue

            val label = info.loadLabel(pm)?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: pkg
            val cacheKey = "$pkg/${activityInfo.name}"
            val cachedIcons = iconCache[cacheKey] ?: runCatching {
                val rawBmp = info.loadIcon(pm)?.toBitmap(width = 88, height = 88) ?: return@runCatching null
                val original = rawBmp.asImageBitmap()
                val mono = createMonochromeBitmap(rawBmp)
                CachedIcons(original = original, monochrome = mono)
            }.getOrNull()?.also { icons ->
                iconCache[cacheKey] = icons
            }

            val firstChar = label.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()
            val indexChar = if (firstChar != null && firstChar in 'A'..'Z') firstChar else '#'

            val isSystem = (activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

            entries.add(
                AppEntry(
                    packageName = pkg,
                    activityName = activityInfo.name,
                    label = label,
                    icon = cachedIcons?.original,
                    monochromeIcon = cachedIcons?.monochrome,
                    indexChar = indexChar,
                    isSystemApp = isSystem
                )
            )
        }

        entries.sortedWith { a, b ->
            collator.compare(a.label, b.label)
        }
    }

    fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart
                if (pkg != null) {
                    iconCache.keys.removeAll { it.startsWith("$pkg/") }
                }
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter)
        }
        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    companion object {
        fun suggestDefaultTabPackages(
            allApps: List<AppEntry>
        ): Pair<List<String>, List<String>> {
            if (allApps.isEmpty()) return emptyList<String>() to emptyList()

            val favoriteKeywords = listOf(
                "camera", "kamera", "youtube", "chrome", "browser",
                "music", "musik", "tiktok", "instagram", "facebook",
                "whatsapp", "phone", "telepon", "dialer", "messages",
                "pesan", "photos", "foto", "gallery", "galeri"
            )
            val workKeywords = listOf(
                "calendar", "kalender", "gmail", "mail", "email",
                "drive", "docs", "sheets", "notes", "catatan",
                "files", "berkas", "calculator", "kalkulator",
                "clock", "jam", "contacts", "kontak", "settings", "setelan"
            )

            val favoriteMatches = allApps.filter { app ->
                val lowerLabel = app.label.lowercase()
                val lowerPkg = app.packageName.lowercase()
                favoriteKeywords.any { kw -> lowerLabel.contains(kw) || lowerPkg.contains(kw) }
            }.distinctBy { it.packageName }.take(8).map { it.packageName }.toMutableList()

            if (favoriteMatches.size < 6) {
                for (app in allApps) {
                    if (favoriteMatches.size >= 7) break
                    if (app.packageName !in favoriteMatches) {
                        favoriteMatches.add(app.packageName)
                    }
                }
            }

            val workMatches = allApps.filter { app ->
                val lowerLabel = app.label.lowercase()
                val lowerPkg = app.packageName.lowercase()
                workKeywords.any { kw -> lowerLabel.contains(kw) || lowerPkg.contains(kw) }
            }.distinctBy { it.packageName }.take(7).map { it.packageName }.toMutableList()

            if (workMatches.size < 4) {
                for (app in allApps) {
                    if (workMatches.size >= 6) break
                    if (app.packageName !in workMatches && app.packageName !in favoriteMatches) {
                        workMatches.add(app.packageName)
                    }
                }
            }

            if (workMatches.isEmpty()) {
                workMatches.addAll(allApps.take(5).map { it.packageName })
            }

            return favoriteMatches.distinct() to workMatches.distinct()
        }
    }
}
