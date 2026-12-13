package com.viami.aamirror.share

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import com.viami.aamirror.R
import com.viami.aamirror.core.SharedTextParser

/** AA Suite in the phone's share menu: the link goes to the car screen. Shows nothing of its own. */
class ShareActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(Intent.EXTRA_TEXT)?.let(SharedTextParser::firstUrl)
        url?.let(ShareInbox::publish)
        val answer = if (url == null) R.string.share_no_link else R.string.share_sent
        Toast.makeText(this, answer, Toast.LENGTH_LONG).show()
        finish()
    }
}
