# Verco Telefoon: regels voor het verkleinen en onleesbaar maken van de code (R8).
# Doel: Google Play krijgt een deobfuscatiebestand (mapping) mee en de app wordt kleiner.

# De Linphone-bouwdoos praat via JNI met de native bibliotheken: daar mag niets hernoemd of weggehaald worden.
-keep class org.linphone.** { *; }
-keep interface org.linphone.** { *; }
-dontwarn org.linphone.**

# Native methoden (JNI) altijd op naam houden.
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# Leesbare crashmeldingen: bestandsnaam en regelnummer bewaren (de echte namen staan in het mapping-bestand).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Optionele onderdelen waar bibliotheken naar verwijzen maar die niet in de app zitten.
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**
-dontwarn com.google.zxing.client.android.**
