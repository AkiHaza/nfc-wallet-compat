package nfc.wallet.compat;

/* JADX INFO: loaded from: classes.dex */
final class CompatPolicy {
    static final String WALLET = "com.finshell.wallet";

    CompatPolicy() {
    }

    static boolean isMissingOsenseHint(Throwable th, Class<?> cls) {
        String message;
        return (th instanceof NoSuchMethodError) && cls == Void.TYPE && (message = th.getMessage()) != null && message.contains("startBackgroundRunning(Landroid/content/Context;ILcom/oplus/osense/task/BgRunningCallback;)V") && message.contains("Lcom/oplus/osense/OsenseResEventClient;");
    }

    static boolean usePlatformEseCheck(boolean vendorSelectionPresent, boolean hasEse, boolean nfcEnabled, boolean walletDefault) {
        return !vendorSelectionPresent && hasEse && nfcEnabled && walletDefault;
    }
}
