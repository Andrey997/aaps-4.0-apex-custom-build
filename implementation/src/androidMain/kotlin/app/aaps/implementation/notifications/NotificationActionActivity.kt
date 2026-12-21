package app.aaps.implementation.notifications

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import app.aaps.core.interfaces.notifications.NotificationAction
import java.util.concurrent.ConcurrentHashMap

/**
 * Runs one button of an alarm in the shade, then closes. It shows nothing.
 *
 * A button in the shade must reach the same action as the button on the card in the app. That
 * action is code, so it cannot travel in an intent: the intent carries the alarm and the button
 * number, and the action is kept here while the alarm is shown. After the action the alarm is
 * dismissed, as the card in the app does.
 */
class NotificationActionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val instanceKey = intent.getIntExtra(EXTRA_INSTANCE_KEY, -1)
        val index = intent.getIntExtra(EXTRA_ACTION_INDEX, -1)
        actions[instanceKey]?.getOrNull(index)?.let { action ->
            action.action()
            onDone?.invoke(instanceKey)
        }
        finish()
    }

    companion object {

        private const val EXTRA_INSTANCE_KEY = "instanceKey"
        private const val EXTRA_ACTION_INDEX = "actionIndex"

        /** Far above the instance keys, which the delete intents use as request codes. */
        private const val REQUEST_CODE_OFFSET = 1_000_000
        private const val MAX_BUTTONS = 8

        private val actions = ConcurrentHashMap<Int, List<NotificationAction>>()

        @Volatile
        private var onDone: ((Int) -> Unit)? = null

        /** Keeps the buttons of the alarm [instanceKey] while it is shown. [dismiss] takes it away after a press. */
        fun remember(instanceKey: Int, buttons: List<NotificationAction>, dismiss: (Int) -> Unit) {
            actions[instanceKey] = buttons
            onDone = dismiss
        }

        /** The alarm is gone: its buttons are no longer valid. */
        fun forget(instanceKey: Int) {
            actions.remove(instanceKey)
        }

        /** One request code per button, so the buttons do not replace each other's intent. */
        fun intent(context: Context, instanceKey: Int, index: Int): PendingIntent {
            val intent = Intent(context, NotificationActionActivity::class.java)
                .putExtra(EXTRA_INSTANCE_KEY, instanceKey)
                .putExtra(EXTRA_ACTION_INDEX, index)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY)
            return PendingIntent.getActivity(
                context,
                REQUEST_CODE_OFFSET + instanceKey * MAX_BUTTONS + index,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
