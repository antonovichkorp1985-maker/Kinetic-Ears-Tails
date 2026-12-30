package com.yellowfire.faradayears.client.render;

/** Round, softly shaded inner ear; normal and white coats use their configured colours. */
final class TigerEarPattern {
    private TigerEarPattern() {}
    static double innerMask(double t,double u) {
        double y=(t-.47D)/.46D, x=u/.82D;
        return unit((1D-x*x-y*y)*2.4D);
    }
    static int frontColor(int outer,int inner,double t,double u) {
        int muted=mix(inner,0x8E8174,.25D);
        return mix(outer,muted,innerMask(t,u)*.82D);
    }
    private static double unit(double v){double t=Math.max(0D,Math.min(1D,v));return t*t*(3D-2D*t);}
    private static int mix(int a,int b,double t){int r=(int)Math.round(((a>>16)&255)*(1-t)+((b>>16)&255)*t);int g=(int)Math.round(((a>>8)&255)*(1-t)+((b>>8)&255)*t);int bl=(int)Math.round((a&255)*(1-t)+(b&255)*t);return r<<16|g<<8|bl;}
}
