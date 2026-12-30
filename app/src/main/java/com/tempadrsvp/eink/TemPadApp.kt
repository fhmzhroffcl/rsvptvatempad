package com.tempadrsvp.eink

import android.app.Application
import com.tempadrsvp.eink.text.CjkFonts
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class TemPadApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        CjkFonts.install(applicationContext)
    }
}
