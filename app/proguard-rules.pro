# Keep native method names.
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep the app package: the activities and receiver are referenced from the
# manifest, and the exploit's own classes are entered reflectively in places
# R8 cannot see. (The old comment claimed exp.c does
# FindClass("df/root/IReporter") — it does not; exp.c is a standalone binary
# with no JNI at all. The keep stays because the package is the app's own.)
-keep class com.primemonir.primerroot.** { *; }

# com.primemonir.primerroot.d2.Harness is entered by app_process, not by app
# code: the launcher names the class in argv and app_process is pointed at
# this APK, so R8 sees no reference to any of it. Without this the vault
# writer is silently shrunk out of a release build.
-keep class com.primemonir.primerroot.d2.** { *; }
-dontwarn com.primemonir.primerroot.d2.**

-dontwarn com.primemonir.primerroot.**
