# JGit and its transitive crypto deps rely on reflection and service loaders.
-keep class org.eclipse.jgit.** { *; }
-keep class org.bouncycastle.** { *; }
-dontwarn org.eclipse.jgit.**
-dontwarn org.bouncycastle.**
-dontwarn org.slf4j.**
-dontwarn javax.naming.**
-dontwarn java.lang.management.**

# Keep service loader metadata used by JGit transport registration.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Room / Hilt generated code is handled by their own consumer rules; nothing extra here.
