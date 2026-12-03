package com.example.adminapp.utils;

import android.text.TextUtils;

// 4-digit PIN validation helper
public class PinHelper {

    public static boolean isValidPin(String pin) {
        if (TextUtils.isEmpty(pin) || pin.length() != 4) {
            return false;
        }
        for (int i = 0; i < pin.length(); i++) {
            if (!Character.isDigit(pin.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
