package io.github.n0valid.simpl3vr;

import android.graphics.*;
import android.view.View;

/** Theme-colored outlines for the headset control panel. */
final class ControlIcon extends View {
    final String key;
    final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path path=new Path();
    ControlIcon(Main host,String key){
        super(host);
        this.key=key;
        pen.setColor(host.ACCENT);pen.setStrokeWidth(1.8f);
        pen.setStyle(Paint.Style.STROKE);pen.setStrokeCap(Paint.Cap.ROUND);
        pen.setStrokeJoin(Paint.Join.ROUND);
    }
    static void attach(Main host,android.widget.TextView label,String key){
        int size=host.dp(24);
        Bitmap stamp=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        ControlIcon icon=new ControlIcon(host,key);
        icon.layout(0,0,size,size);
        icon.draw(new Canvas(stamp));
        android.graphics.drawable.BitmapDrawable drawable=new android.graphics.drawable.BitmapDrawable(host.getResources(),stamp);
        drawable.setBounds(0,0,size,size);
        label.setCompoundDrawablesRelative(drawable,null,null,null);
        label.setCompoundDrawablePadding(host.dp(12));
    }
    void line(Canvas c,float x,float y,float a,float b){c.drawLine(x,y,a,b,pen);}
    void box(Canvas c,float x,float y,float a,float b,float r){c.drawRoundRect(x,y,a,b,r,r,pen);}
    @Override protected void onDraw(Canvas c){
        c.save();c.translate(getWidth()/2f,getHeight()/2f);
        float scale=Math.min(getWidth()-getPaddingLeft()-getPaddingRight(),getHeight()-getPaddingTop()-getPaddingBottom())/24f;
        c.scale(scale,scale);c.translate(-12,-12);
        path.reset();
        switch(key){
            case "Search":
                c.drawCircle(10,10,6.5f,pen);line(c,15,15,21,21);break;
            case "Browser":
                c.drawCircle(12,12,9,pen);
                c.drawOval(8,3,16,21,pen);line(c,3,12,21,12);break;
            case "Downloads":
                line(c,12,2,12,14);line(c,7,9,12,14);line(c,17,9,12,14);
                path.moveTo(3,15);path.lineTo(3,20);path.lineTo(21,20);path.lineTo(21,15);c.drawPath(path,pen);break;
            case "Refresh":
                c.drawArc(3,3,21,21,42,282,false,pen);
                line(c,20,2,20,8);line(c,14,8,20,8);break;
            case "Recenter":
                c.drawCircle(12,12,7,pen);c.drawCircle(12,12,1,pen);
                for(int i=0;i<4;i++){line(c,12,2,12,6);c.rotate(90,12,12);}break;
            case "Controls":
                for(int y=5;y<20;y+=7){
                    int x=y==12?16:8;
                    line(c,2,y,x-2,y);line(c,x+2,y,22,y);c.drawCircle(x,y,2,pen);
                }break;
            case "Android":
                c.drawArc(2,8,22,28,180,180,false,pen);line(c,2,18,22,18);
                line(c,7,9,4,5);line(c,17,9,20,5);
                c.drawCircle(8,14,.5f,pen);c.drawCircle(16,14,.5f,pen);break;
            case "Chat":
                path.moveTo(4,17);path.quadTo(2,15,2,11);path.quadTo(2,3,12,3);
                path.quadTo(22,3,22,11);path.quadTo(22,19,12,19);path.lineTo(9,19);
                path.lineTo(3,21);path.close();c.drawPath(path,pen);line(c,8,11,16,11);break;
            case "Wi-Fi":
                for(int i=4;i<16;i+=5)c.drawArc(12-i,19-i,12+i,19+i,228,84,false,pen);
                c.drawCircle(12,19,.55f,pen);break;
            case "Bluetooth":
                path.moveTo(5,6);path.lineTo(18,16);path.lineTo(11,22);path.lineTo(11,2);
                path.lineTo(18,8);path.lineTo(5,18);c.drawPath(path,pen);break;
            case "Microphone":
                box(c,9,2,15,14,3);c.drawArc(5,4,19,18,0,180,false,pen);
                line(c,12,18,12,22);line(c,9,22,15,22);break;
            case "VR":
                box(c,2,5,22,18,4);c.drawCircle(8,12,2.2f,pen);c.drawCircle(16,12,2.2f,pen);break;
            case "Window manager":
                box(c,2,4,14,14,2);box(c,10,10,22,20,2);break;
            case "Travel mode":
                path.moveTo(3,12);path.lineTo(21,3);path.lineTo(12,21);path.lineTo(10,14);
                path.close();c.drawPath(path,pen);line(c,10,14,17,7);break;
            case "Cast":
                path.moveTo(3,8);path.lineTo(3,4);path.lineTo(21,4);path.lineTo(21,19);path.lineTo(15,19);
                c.drawPath(path,pen);for(int i=1;i<11;i+=4)c.drawArc(3-i,20-i,3+i,20+i,270,90,false,pen);break;
            case "Do not disturb":
                c.drawCircle(12,12,9,pen);line(c,8,12,16,12);break;
            case "Boundary":
                path.moveTo(12,2);path.lineTo(20,6);path.lineTo(20,13);path.quadTo(19,18,12,22);
                path.quadTo(5,18,4,13);path.lineTo(4,6);path.close();c.drawPath(path,pen);
                line(c,8,12,11,15);line(c,11,15,16,9);break;
            case "Battery saver":
                box(c,2,6,19,18,2);line(c,22,10,22,14);line(c,8,12,13,12);line(c,10.5f,9.5f,10.5f,14.5f);break;
            case "Virtual display":
                box(c,2,4,22,17,2);line(c,12,17,12,21);line(c,8,21,16,21);break;
            case "Link":
                c.rotate(-42,12,12);box(c,1,8,10,16,4);box(c,14,8,23,16,4);line(c,7,12,17,12);break;
            case "Accessibility":
                c.drawCircle(12,4,2,pen);line(c,4,8,20,8);line(c,12,8,12,13);
                line(c,12,13,7,21);line(c,12,13,17,21);break;
            default:
                c.drawCircle(12,12,7.5f,pen);c.drawCircle(12,12,3,pen);
                for(int i=0;i<8;i++){line(c,12,2,12,4);c.rotate(45,12,12);}
        }
        c.restore();
    }
}
