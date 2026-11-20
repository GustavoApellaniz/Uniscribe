# Keep line numbers for readable crash reports in Play Console.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# kotlinx.serialization: keep generated serializers of the app models.
-keepclassmembers class com.uniscribe.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.uniscribe.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.uniscribe.app.**$$serializer { *; }

# Room, Firebase, Compose and Navigation ship their own consumer rules.
