# Keep source locations in R8-mapped crash reports.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep runtime annotations and generic signatures used by Android/Kotlin libraries.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
