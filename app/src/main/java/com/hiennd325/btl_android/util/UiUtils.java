package com.hiennd325.btl_android.util;

import android.content.Context;

public final class UiUtils {

    private UiUtils() {
    }

    public static float dpToPx(Context context, float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }

    public static float spToPx(Context context, float sp) {
        return sp * context.getResources().getDisplayMetrics().scaledDensity;
    }
}
