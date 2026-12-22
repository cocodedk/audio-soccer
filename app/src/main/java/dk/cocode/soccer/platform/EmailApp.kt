package dk.cocode.soccer.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

private const val ADDRESS = "bb@cocode.dk" // the contact address of the privacy policy

// Opens the email app the player uses. The game itself has no internet permission and sends nothing. context: the activity.
class EmailApp(private val context: Context) : Mail {
    override fun compose(title: String, text: String, noApp: String): Boolean {
        val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        val email = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
            .putExtra(Intent.EXTRA_EMAIL, arrayOf(ADDRESS))
            .putExtra(Intent.EXTRA_SUBJECT, "Audio Soccer $version: $title")
            .putExtra(Intent.EXTRA_TEXT, text)
        return try {
            context.startActivity(email)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, noApp, Toast.LENGTH_LONG).show()
            false
        }
    }
}
