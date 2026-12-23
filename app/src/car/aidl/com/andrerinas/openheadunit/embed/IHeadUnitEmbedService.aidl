package com.andrerinas.openheadunit.embed;

import android.view.Surface;
import com.andrerinas.openheadunit.embed.IHeadUnitEmbedCallback;

interface IHeadUnitEmbedService {
    boolean attachSurface(in Surface surface, int width, int height, int densityDpi);
    boolean resizeSurface(int width, int height, int densityDpi);
    void detachSurface();
    boolean sendTouch(int action, int actionIndex, in int[] pointerIds, in float[] xs, in float[] ys, long eventTime);
    String getSessionState();
    void registerCallback(IHeadUnitEmbedCallback callback);
    void unregisterCallback(IHeadUnitEmbedCallback callback);
}
