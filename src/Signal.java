package io.github.n0valid.simpl3vr;

// Draw in virtual units so the reveal stays centered at any panel aspect ratio.
final class Signal {
    interface Ink {void glyph(char ch, float x,float y,int light,boolean title);}
    static final int DURATION=3200;
    static final String RAMP="  ..:-*+%#@@@";
    static final String NAME="SIMPL3 VR";
    static float ease(float x){
        x=Math.max(0,Math.min(1,x));return x*x*(3-2*x);
    }
    static void frame(Ink ink,float t,float width,float height){
        float arrive=ease(t*5), leave=ease((t-.72f)*4);
        int tick=(int)(t*39);
        int nx=(int)(width/31)+1,ny=(int)(height/34)+1;
        for(int j=-ny;j<=ny;j++){
            float y=j*17;
            double arc=Math.sin(j*.18+t*4);
            for(int i=-nx;i<=nx;i++){
                float x=i*15.5f;
                int seed=(i*17389+j*75223+i*j*193)&65535;
                double u=x*.009+arc*.39;
                double v=y*.012+Math.sin(u+t*3)*.6;
                double wave=Math.sin(u+v+t*4.8)+.57*Math.cos(v*1.6-u*.56+t*6)+.31*Math.sin(u*2.1+v*.8-t*6);
                double r=Math.sqrt(x*x+y*y);
                double front=(r-t*1040+120)/74;
                float pulse=(float)Math.exp(-front*front);
                float field=(float)(.39+.26*wave+.13*Math.sin(seed+tick*.42));
                float amp=Math.max(0,Math.min(1,field+.42f*pulse));
                int k=(int)(amp*(RAMP.length()-1));
                if(k<2)continue;
                float mask=.12f+.88f*ease((Math.abs(x)-91)/72+Math.abs(y)/56);
                int l=(int)((7+amp*amp*40+pulse*27)*mask*arrive*(1-leave));
                if(l>2)ink.glyph(RAMP.charAt(k),x,y,l,false);
            }
        }
        for(int n=0;n<NAME.length();n++){
            float a=ease((t-.14f-.026f*n)*9);
            if(a<=0||NAME.charAt(n)==' ')continue;
            char c=a<.93f?RAMP.charAt(5+(tick+n*3)%8):NAME.charAt(n);
            float x=(n-4)*(19+6*(1-a)+12*leave);
            float y=(1-a)*(n%2==0?12:-12);
            ink.glyph(c,x,y,(int)(255*a*(1-leave)),true);
        }
    }
}
