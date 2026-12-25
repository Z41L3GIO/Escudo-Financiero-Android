# ProGuard / R8 rules for Escudo Financiero Pro
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations

# Keep app data models (SIPRES, LoanApp, FraudCatalog, ComplaintDraft, VaultMetadata)
-keep class com.example.data.model.** { *; }

# Keep kotlinx.serialization companions, serializers, and @SerialName fields (including private vault records)
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    public static final ** INSTANCE;
}

-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}

-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** {
    *** Companion;
}
-keepclasseswithmembers class com.example.** {
    kotlinx.serialization.KSerializer serializer(...);
}
