package dev.pirc.platform

import android.content.Context
import android.content.pm.PackageManager

// Build-time configuration supplied by the app manifest. Empty by default,
// which disables push without requiring a private server in the source.
fun ntfyBaseUrl(context: Context): String =
    context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
        .metaData?.getString("pipal_ntfy_base_url").orEmpty().trimEnd('/')
