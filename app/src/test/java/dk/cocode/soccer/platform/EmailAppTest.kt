package dk.cocode.soccer.platform

import android.app.Activity
import android.content.ClipboardManager
import android.content.Intent
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
class EmailAppTest {
    private val activity = Robolectric.buildActivity(Activity::class.java).get()

    @Test
    fun opensAnEmailToUsWithTheTitleAndTheText() {
        assertTrue(EmailApp(activity).compose("stage 4", "the log", "no app"))
        val email = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_SENDTO, email.action)
        assertEquals("mailto:", email.dataString)
        assertArrayEquals(arrayOf("bb@cocode.dk"), email.getStringArrayExtra(Intent.EXTRA_EMAIL))
        val subject = checkNotNull(email.getStringExtra(Intent.EXTRA_SUBJECT))
        assertTrue(subject, subject.startsWith("Audio Soccer ") && subject.endsWith(": stage 4"))
        assertEquals("the log", email.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun copiesTheSameForAnEmailOfThePlayersOwn() {
        EmailApp(activity).copy("stage 4", "\n\nthe log", "copied")
        val clip = checkNotNull(activity.getSystemService(ClipboardManager::class.java).primaryClip).getItemAt(0).text.toString()
        assertTrue(clip, clip.startsWith("Audio Soccer ") && clip.endsWith(": stage 4\n\nthe log"))
        assertEquals("copied", ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun withNoEmailAppItSaysSo() {
        shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true)
        assertFalse(EmailApp(activity).compose("stage 4", "the log", "no app"))
        assertEquals("no app", ShadowToast.getTextOfLatestToast())
    }
}
