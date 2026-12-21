package com.blur.notch.notificationbar.service

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.preferences.AutoBackupPolicy
import com.blur.notch.notificationbar.data.preferences.SetupBackupCodec
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** D-137: daily setup backup into a user-picked SAF folder (Pro). Platform JobScheduler; no extra library. */
class AutoBackupJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters): Boolean {
        scope.launch {
            runCatching { runBackup(applicationContext) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean = true

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val JOB_ID = 47_101
        private const val PREFS = "auto_backup"
        private const val KEY_TREE = "tree"
        private const val KEY_LAST = "last_ok_at"
        private const val KEY_FAILED_AT = "last_failed_at"
        private const val KEY_LOST = "folder_lost"

        fun folder(context: Context): Uri? =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TREE, null)?.let(Uri::parse)

        fun lastBackupAt(context: Context): Long = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST, 0L)

        /** True after the picked folder became unreachable (grant revoked / folder deleted); the job is cancelled. */
        fun folderLost(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LOST, false)

        private fun markFailed(context: Context, folderLost: Boolean) {
            if (folderLost) context.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID)
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(KEY_FAILED_AT, System.currentTimeMillis())
                .apply { if (folderLost) putBoolean(KEY_LOST, true).remove(KEY_TREE) }
                .apply()
        }

        fun enable(context: Context, tree: Uri) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_TREE, tree.toString()).remove(KEY_LOST).remove(KEY_FAILED_AT).apply()
            val job = JobInfo.Builder(JOB_ID, ComponentName(context, AutoBackupJobService::class.java))
                .setPeriodic(24 * 60 * 60 * 1000L)
                .setRequiresBatteryNotLow(true)
                .setPersisted(true)
                .build()
            context.getSystemService(JobScheduler::class.java)?.schedule(job)
        }

        fun disable(context: Context) {
            context.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID)
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.getString(KEY_TREE, null)?.let { tree ->
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        Uri.parse(tree), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                }
            }
            prefs.edit().remove(KEY_TREE).remove(KEY_LOST).remove(KEY_FAILED_AT).apply()
        }

        /** Writes today's file (replacing a same-day one) and prunes old auto files. False when it couldn't. */
        suspend fun runBackup(context: Context): Boolean {
            val tree = folder(context) ?: return false
            if (!Entitlements.getInstance(context).canUseResolved(Feature.AUTO_BACKUP)) return false
            val granted = context.contentResolver.persistedUriPermissions.any { it.uri == tree && it.isWritePermission }
            if (!granted) { markFailed(context, folderLost = true); return false }
            val ok = try {
                writeBackup(context, tree)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: SecurityException) {
                markFailed(context, folderLost = true); return false
            } catch (e: java.io.FileNotFoundException) {
                markFailed(context, folderLost = true); return false // folder deleted
            } catch (e: Exception) {
                false
            }
            if (!ok) markFailed(context, folderLost = false)
            return ok
        }

        private suspend fun writeBackup(context: Context, tree: Uri): Boolean {
            val resolver = context.contentResolver
            val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
            val existing = mutableMapOf<String, Uri>()
            resolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { c -> while (c.moveToNext()) existing[c.getString(1)] = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)) }
            val now = System.currentTimeMillis()
            val name = AutoBackupPolicy.fileName(now)
            val target = existing[name] ?: DocumentsContract.createDocument(resolver, parent, "application/json", name) ?: return false
            val json = SetupBackupCodec.encode(AuroraPreferences(context).exportSetup(), now)
            resolver.openOutputStream(target, "wt")?.use { it.write(json.toByteArray()) } ?: return false
            AutoBackupPolicy.toDelete(existing.keys.toList() + name).forEach { old ->
                existing[old]?.let { runCatching { DocumentsContract.deleteDocument(resolver, it) } }
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_LAST, now).remove(KEY_FAILED_AT).apply()
            return true
        }
    }
}
