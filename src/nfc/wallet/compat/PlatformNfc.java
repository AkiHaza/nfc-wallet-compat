package nfc.wallet.compat;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.nfc.NfcAdapter;
import android.provider.Settings;
import java.util.function.Consumer;

/* JADX INFO: loaded from: classes.dex */
final class PlatformNfc {
    PlatformNfc() {
    }

    static boolean openWalletSettings(Context context) {
        return openWalletSettings(action -> context.startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
    }

    static boolean openWalletSettings(Consumer<String> launch) {
        for (String action : new String[]{Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, Settings.ACTION_NFC_SETTINGS}) {
            try {
                launch.accept(action);
                return true;
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                // Do not retry the broken NFC_PAYMENT_SETTINGS activity.
            }
        }
        return false;
    }

    static boolean walletIsDefault(Context context) throws ReflectiveOperationException {
        NfcAdapter defaultAdapter = NfcAdapter.getDefaultAdapter(context);
        if (defaultAdapter == null || !defaultAdapter.isEnabled()) {
            return false;
        }
        Class<?> cls = Class.forName("android.nfc.cardemulation.CardEmulation");
        return Boolean.TRUE.equals(cls.getMethod("isDefaultServiceForCategory", ComponentName.class, String.class).invoke(cls.getMethod("getInstance", NfcAdapter.class).invoke(null, defaultAdapter), new ComponentName("com.finshell.wallet", "com.nearme.wallet.nfc.CardService"), "payment"));
    }

    static boolean useEseFallback(Context context) throws ReflectiveOperationException {
        boolean z = false;
        String str = (String) Class.forName("android.provider.Settings$Global").getMethod("getString", ContentResolver.class, String.class).invoke(null, context.getContentResolver(), "nfc_multise_active");
        NfcAdapter defaultAdapter = NfcAdapter.getDefaultAdapter(context);
        boolean z2 = (str == null || str.isEmpty()) ? false : true;
        boolean zHasSystemFeature = context.getPackageManager().hasSystemFeature("android.hardware.nfc.ese");
        if (defaultAdapter != null && defaultAdapter.isEnabled()) {
            z = true;
        }
        return CompatPolicy.usePlatformEseCheck(z2, zHasSystemFeature, z, walletIsDefault(context));
    }
}
