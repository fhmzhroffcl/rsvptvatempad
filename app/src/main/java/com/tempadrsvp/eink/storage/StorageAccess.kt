package com.tempadrsvp.eink.storage

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import java.io.File

object StorageAccess {
    const val REQ_READ = 71

    fun hasPermission(activity: Activity): Boolean {
        return if (Build.VERSION.SDK_INT >= 30) {
            Environment.isExternalStorageManager()
        } else {
            activity.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasAccess(activity: Activity): Boolean {
        return hasPermission(activity) || canReadBooksDir()
    }

    fun request(activity: Activity) {
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:${activity.packageName}")
                }
                activity.startActivity(intent)
                return
            } catch (_: Exception) {
                try {
                    activity.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                    return
                } catch (_: Exception) {
                }
            }
        }
        activity.requestPermissions(
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE),
            REQ_READ
        )
    }

    fun primaryStorage(): File {
        val ext = Environment.getExternalStorageDirectory()
        return if (ext != null && ext.exists()) ext else File("/storage/emulated/0")
    }

    fun defaultBooksDir(): File = File(primaryStorage(), "Books")

    fun ensureBooksDir(): File {
        val dir = defaultBooksDir()
        try {
            if (!dir.exists()) dir.mkdirs()
        } catch (_: Exception) {
        }
        return dir
    }

    fun candidateBookDirs(preferred: String? = null): List<File> {
        val root = primaryStorage()
        val dirs = LinkedHashSet<File>()
        if (!preferred.isNullOrBlank()) dirs.add(File(preferred))
        dirs.add(File(root, "Books"))
        dirs.add(File(root, "books"))
        dirs.add(File(root, "Download"))
        dirs.add(File(root, "Documents"))
        dirs.add(File(root, "eBooks"))
        dirs.add(File(root, "EBooks"))
        // Mounted external SD cards: /storage/<uuid>/Books
        File("/storage").listFiles()?.forEach { mount ->
            if (mount.isDirectory && mount.name != "emulated" && mount.name != "self") {
                dirs.add(File(mount, "Books"))
                dirs.add(mount)
            }
        }
        return dirs.toList()
    }

    private fun canReadBooksDir(): Boolean {
        val books = defaultBooksDir()
        return try {
            books.exists() && books.canRead() && (books.list() != null)
        } catch (_: Exception) {
            false
        }
    }
}
