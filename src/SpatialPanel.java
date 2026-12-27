package io.github.n0valid.simpl3vr;

/** Separate instance so the VR display never reuses the Home activity task. */
public final class SpatialPanel extends Main {
    @Override public void onBackPressed(){
        if(browser==null && page==null && section==0)toggleFull();
        else super.onBackPressed();
    }
}
