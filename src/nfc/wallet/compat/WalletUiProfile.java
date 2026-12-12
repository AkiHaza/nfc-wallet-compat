package nfc.wallet.compat;

import android.content.Context;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Obfuscated NFC helpers are specific to the wallet build, not interchangeable. */
enum WalletUiProfile {
    V551053(551053, "iv.i"),
    V553003(553003, "eu.i");

    final int version;
    final String owner;

    WalletUiProfile(int version, String owner) {
        this.version = version;
        this.owner = owner;
    }

    boolean supportsDevice(String model, int sdk) {
        return this == V551053 || ("PJD110".equals(model) && sdk == 37);
    }

    static Method contextMethod(Class<?> owner, String name, Class<?> result) throws NoSuchMethodException {
        Method method = owner.getDeclaredMethod(name, Context.class);
        if (!Modifier.isStatic(method.getModifiers()) || method.getReturnType() != result) {
            throw new NoSuchMethodException(owner.getName() + "." + name);
        }
        return method;
    }
}
