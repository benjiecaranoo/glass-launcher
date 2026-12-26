# Launcher has no reflection-based serialization. Keep the ViewModel constructor
# reachable for the default ViewModelProvider factory.
-keep class com.cleanlauncher.** extends androidx.lifecycle.ViewModel {
    <init>(...);
}
