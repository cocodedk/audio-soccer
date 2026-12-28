package dk.cocode.soccer.platform

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

private const val ADDRESS = "bb@cocode.dk" // the contact address of the privacy policy

// Opens the email app the player uses. The game itself has no internet permission and sends nothing. context: the activity.
class EmailApp(private val context: Context) : Mail {
    override fun compose(title: String, text: String, noApp: String): Boolean {
        val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(ADDRESS))
            .putExtra(Intent.EXTRA_SUBJECT, subject(title))
            .putExtra(Intent.EXTRA_TEXT, text)
        return try {
            context.startActivity(email)
            true
        } catch (_: ActivityNotFoundException) {
            show(noApp)
            false
        }
    }

    override fun copy(title: String, text: String, done: String) {
        val clip = ClipData.newPlainText(title, subject(title) + text)
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
        show(done)
    }

    private fun show(what: String) = Toast.makeText(context, what, Toast.LENGTH_LONG).show()

    private fun subject(title: String): String {
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        return "Audio Soccer $version: $title"
    }
}
