package ai.maidmatch.utils

import android.content.Context
import android.content.ContextWrapper
import android.os.LocaleList
import java.util.Locale

class MyContextWrapper(base: Context) : ContextWrapper(base) {
    companion object {
        fun wrap(context: Context, newLocale: Locale): ContextWrapper {
            Locale.setDefault(newLocale) // Make sure Java default is correct

            val res = context.resources
            val config = res.configuration
            val localeList = LocaleList(newLocale)
            LocaleList.setDefault(localeList)
            config.setLocales(localeList)

            return MyContextWrapper(context.createConfigurationContext(config))
        }
    }
}
