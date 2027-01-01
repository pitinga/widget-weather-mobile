# ProGuard rules for widget-weather-mobile

# Keep readable stack traces for Google Play Console (mapping.txt)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve WorkManager worker and AppWidget entry points
-keep class br.com.pitinga.widgetweather.data.WeatherWorker { *; }
-keep class br.com.pitinga.widgetweather.widget.** { *; }
