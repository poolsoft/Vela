package com.andrerinas.openheadunit.embed;

interface IHeadUnitEmbedCallback {
    void onSessionStateChanged(String state, String transport);
    void onVideoSizeChanged(int width, int height);
}
