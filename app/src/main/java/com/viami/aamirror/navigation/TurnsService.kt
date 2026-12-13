package com.viami.aamirror.navigation

import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import com.google.android.libraries.mapsplatform.turnbyturn.TurnByTurnManager

/** Where the navigator sends the next turn, about once a second. */
class TurnsService : Service() {

    private val reader = TurnByTurnManager.createInstance()

    private val messenger = Messenger(Handler(Looper.getMainLooper()) { message: Message ->
        if (message.what == TurnByTurnManager.MSG_NAV_INFO) {
            Navigation.turns.value = reader.readNavInfoFromBundle(message.data)
        }
        true
    })

    override fun onBind(intent: Intent?) = messenger.binder
}
