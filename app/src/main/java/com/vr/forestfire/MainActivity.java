package com.vr.forestfire;

import android.os.Bundle;
import com.google.vr.sdk.base.GvrActivity;
import com.google.vr.sdk.base.GvrView;

public class MainActivity extends GvrActivity {

    private VRRenderer renderer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        GvrView gvrView = (GvrView) findViewById(R.id.gvr_view);

        // Setup the renderer
        renderer = new VRRenderer(this);
        gvrView.setRenderer(renderer);
        
        // Associate the gvrView with the activity
        setGvrView(gvrView);
    }

    @Override
    public void onCardboardTrigger() {
        super.onCardboardTrigger();
        if (renderer != null) {
            renderer.onTrigger();
        }
    }
}
