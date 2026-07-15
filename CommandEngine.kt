package com.example.commands

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class CommandResult {
    data class Success(val responseText: String, val action: (() -> Unit)? = null) : CommandResult()
    data class OpenApp(val packageName: String, val responseText: String) : CommandResult()
    data class WebSearch(val query: String, val responseText: String) : CommandResult()
    data class Conversational(val userPrompt: String) : CommandResult()
}

class JarvisCommandEngine(private val context: Context) {
    fun parseCommand(input: String): CommandResult {
        val clean = input.lowercase(Locale.ROOT).trim()

        // 1. Time Command
        if (clean.contains("time") || clean.contains("samay") || (clean.contains("baja") && clean.contains("kya"))) {
            val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val timeStr = sdf.format(Date())
            return CommandResult.Success(
                responseText = "The current time is $timeStr.",
                action = null
            )
        }

        // 2. Date Command
        if (clean.contains("date") || clean.contains("tarikh") || clean.contains("dinank") || clean.contains("aaj kaun sa din")) {
            val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
            val dateStr = sdf.format(Date())
            return CommandResult.Success(
                responseText = "Today is $dateStr.",
                action = null
            )
        }

        // 3. Settings Command
        if (clean.contains("settings kholo") || clean.contains("open settings") || clean.contains("setting kholo")) {
            return CommandResult.Success(
                responseText = "Opening Android Settings.",
                action = {
                    val intent = Intent(Settings.ACTION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            )
        }

        // 4. YouTube Command
        if (clean.contains("youtube") && (clean.contains("kholo") || clean.contains("open") || clean.contains("chalao"))) {
            return CommandResult.Success(
                responseText = "Opening YouTube.",
                action = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            )
        }

        // 5. Browser / Google command
        if (clean.startsWith("open google") || clean.startsWith("google kholo") || clean.startsWith("open browser") || clean.startsWith("browser kholo")) {
            return CommandResult.Success(
                responseText = "Opening Google in the browser.",
                action = {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                }
            )
        }

        // 6. Web Search
        if (clean.contains("search for") || clean.contains("google par search") || clean.contains("dhundo") || clean.startsWith("search ")) {
            val query = when {
                clean.contains("search for") -> clean.substringAfter("search for").trim()
                clean.startsWith("search ") -> clean.substringAfter("search ").trim()
                clean.contains("google par search") -> clean.substringBefore("google par search").trim()
                clean.contains("dhundo") -> clean.substringBefore("dhundo").trim()
                else -> clean
            }
            if (query.isNotEmpty()) {
                return CommandResult.WebSearch(
                    query = query,
                    responseText = "Searching Google for '$query'."
                )
            }
        }

        // 7. General Application Launcher
        if (clean.startsWith("open ") || clean.endsWith(" kholo") || clean.endsWith(" chalao")) {
            val appName = when {
                clean.startsWith("open ") -> clean.substringAfter("open ").trim()
                clean.endsWith(" kholo") -> clean.substringBefore(" kholo").trim()
                clean.endsWith(" chalao") -> clean.substringBefore(" chalao").trim()
                else -> ""
            }
            if (appName.isNotEmpty()) {
                val pm = context.packageManager
                val packages = pm.getInstalledPackages(0)
                for (pkg in packages) {
                    val appInfo = pkg.applicationInfo ?: continue
                    val label = appInfo.loadLabel(pm).toString().lowercase(Locale.ROOT)
                    if (label.contains(appName) || appName.contains(label)) {
                        val packageName = pkg.packageName
                        return CommandResult.OpenApp(
                            packageName = packageName,
                            responseText = "Opening ${appInfo.loadLabel(pm)}."
                        )
                    }
                }
            }
        }

        // 8. Default Conversational Fallback
        return CommandResult.Conversational(userPrompt = input)
    }

    fun openAppByPackageName(packageName: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun performWebSearch(query: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
