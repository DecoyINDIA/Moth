# No broad keep rules. Android entry points and Compose are handled by AGP/library rules.

# Release builds drop informational logging. The counter's MothCalibration lines are structural (class names,
# counts) but are diagnostics for tester builds only. Warnings stay.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
