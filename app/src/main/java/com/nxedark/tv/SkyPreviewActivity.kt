package com.nxedark.tv

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager

class SkyPreviewActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(SkyView(this))
    }
}
