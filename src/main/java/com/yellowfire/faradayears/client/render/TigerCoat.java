package com.yellowfire.faradayears.client.render;

/** Tiger tail ring pattern. The configured base colour remains customizable. */
final class TigerCoat {
    private TigerCoat() {}
    static int color(int base,double t) {
        t=Math.max(0D,Math.min(1D,t));
        double band=Math.sin(t*Math.PI*14D + .22D*Math.sin(t*Math.PI*6D));
        double stripe=unit((band-.12D)/.38D)*.90D;
        double tip=unit((t-.94D)/.06D)*.96D;
        return mix(base,0x171514,Math.max(stripe,tip));
    }
    private static double unit(double x){double a=Math.max(0D,Math.min(1D,x));return a*a*(3D-2D*a);}
    private static int mix(int a,int b,double q){int r=(int)Math.round(((a>>16)&255)*(1-q)+((b>>16)&255)*q);int g=(int)Math.round(((a>>8)&255)*(1-q)+((b>>8)&255)*q);int bl=(int)Math.round((a&255)*(1-q)+(b&255)*q);return (r<<16)|(g<<8)|bl;}
}
