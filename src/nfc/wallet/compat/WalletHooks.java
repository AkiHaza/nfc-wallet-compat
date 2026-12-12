package nfc.wallet.compat;

import android.content.Context;
import android.os.Build;
import android.util.Log;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

final class WalletHooks {
    private static final AtomicBoolean loggedPower = new AtomicBoolean();
    private static final AtomicBoolean loggedFallback = new AtomicBoolean();

    static void install(XposedInterface api, ClassLoader loader) {
        try {
            Class<?> owner = Class.forName("com.finshell.freeze.sysquota.LongTimeUnfreezeManager", false, loader);
            int count = 0;
            for (Method method : owner.getDeclaredMethods()) {
                if (!"doCheckLongUnfreeze".equals(method.getName())) continue;
                api.hook(method).setId("wallet.osense").intercept(chain -> powerHint(api, chain));
                count++;
            }
            log(api, "Wallet power hooks installed: " + count);
        } catch (Exception | LinkageError error) {
            log(api, "Wallet power interface unavailable: " + error);
        }
        boolean installed = false;
        for (WalletUiProfile profile : WalletUiProfile.values()) {
            if (!profile.supportsDevice(Build.MODEL, Build.VERSION.SDK_INT)) continue;
            try {
                Class<?> owner = Class.forName(profile.owner, false, loader);
                Method selection = WalletUiProfile.contextMethod(owner, "N", boolean.class);
                if (profile == WalletUiProfile.V553003) {
                    // M is the real default-payment check. Verify its shape, never replace it.
                    WalletUiProfile.contextMethod(owner, "M", boolean.class);
                    Method settings = WalletUiProfile.contextMethod(owner, "i0", void.class);
                    api.hook(settings).setId("wallet.payment-settings").intercept(chain -> paymentSettings(api, chain));
                }
                api.hook(selection).setId("wallet.nfc-ui." + profile.version)
                        .intercept(chain -> nfcCapability(api, chain, profile));
                installed = true;
                log(api, "Wallet NFC UI hooks installed: " + profile.version);
            } catch (ClassNotFoundException | NoSuchMethodException absent) {
                // Another build may not contain this helper at all.
            } catch (Exception | LinkageError error) {
                log(api, "Wallet UI hook unavailable: " + error);
            }
        }
        if (!installed) log(api, "No matching wallet NFC UI interface");
    }

    static Object powerHint(XposedInterface api, XposedInterface.Chain chain) throws Throwable {
        try { return chain.proceed(); }
        catch (Throwable original) {
            if (!CompatPolicy.isMissingOsenseHint(original, ((Method) chain.getExecutable()).getReturnType())) {
                throw original;
            }
            if (loggedPower.compareAndSet(false, true)) log(api, "Ignored missing Osense background hint");
            return null;
        }
    }

    private static boolean matchesWallet(Context context, WalletUiProfile profile) throws Exception {
        return context != null && CompatPolicy.WALLET.equals(context.getPackageName())
                && context.getPackageManager().getPackageInfo(CompatPolicy.WALLET, 0).getLongVersionCode() == profile.version
                && WalletIdentity.matches(context, android.os.Process.myUid());
    }

    static Object nfcCapability(XposedInterface api, XposedInterface.Chain chain, WalletUiProfile profile) throws Throwable {
        Object original = chain.proceed();
        if (!Boolean.FALSE.equals(original)) return original;
        Context context = (Context) chain.getArg(0);
        try {
            if (matchesWallet(context, profile) && PlatformNfc.useEseFallback(context)) {
                if (loggedFallback.compareAndSet(false, true)) log(api, "Using Android NFC default and eSE capability; vendor selection absent");
                return true;
            }
        } catch (Exception | LinkageError error) {
            log(api, "NFC fallback unavailable: " + error.getClass().getSimpleName());
        }
        return original;
    }

    static Object paymentSettings(XposedInterface api, XposedInterface.Chain chain) throws Throwable {
        Context context = (Context) chain.getArg(0);
        boolean redirect = false;
        try {
            redirect = matchesWallet(context, WalletUiProfile.V553003);
        } catch (Exception | LinkageError error) {
            log(api, "Wallet settings identity check failed: " + error.getClass().getSimpleName());
        }
        if (!redirect) return chain.proceed();
        // The original intent resolves successfully, but Settings crashes in onCreate.
        if (!PlatformNfc.openWalletSettings(context)) log(api, "Default app and NFC settings unavailable");
        return null;
    }

    static void log(XposedInterface api, String message) {
        api.log(Log.INFO, "NfcWalletCompat", message);
    }
}
