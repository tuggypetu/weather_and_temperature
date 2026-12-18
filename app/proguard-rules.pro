# Project specific R8 / ProGuard rules.
# The app only uses AndroidX, Material Components and the platform's org.json, which ship
# their own consumer rules, so nothing else needs to be kept here.

# Keep file names and line numbers so that crash reports in the Play Console stay readable
# (the deobfuscation mapping is included in the app bundle automatically).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
