# Navigation 3 keys use kotlinx.serialization; the library ships its own rules.
# Add keep rules here only with a comment that says why.

# kotlinx-datetime 0.9.0: TimeZone.toString() uses this class, which is not in the Android SDK.
# Never call it, also not through a string template or a data class; TimeZone.id is safe.
-dontwarn java.time.zone.ZoneRulesProvider
