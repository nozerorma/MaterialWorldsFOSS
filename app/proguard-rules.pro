# Keep WallpaperService and BroadcastReceivers
-keep class org.foss.materialworlds.service.** { *; }
-keepclassmembers enum org.foss.materialworlds.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
