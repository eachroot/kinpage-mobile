# Keep WorkManager workers instantiated via reflection
-keep class org.eachroot.kinpage.mobile.DeliveryWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
