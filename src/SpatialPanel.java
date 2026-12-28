package io.github.n0valid.simpl3vr;

/** Separate instance so the VR display never reuses the Home activity task. */
public final class SpatialPanel extends Main {
    @Override public void onCreate(android.os.Bundle state){
        VrStatus.step(this,"Creating library controls");
        super.onCreate(state);
        stage.postOnAnimation(()->{
            if(!isFinishing()&&!isDestroyed())Immersive.panelReady();
        });
    }
    @Override public void onBackPressed(){
        if(updateDialog==null && tools==null && browser==null && page==null && section==0)toggleFull();
        else super.onBackPressed();
    }
}
