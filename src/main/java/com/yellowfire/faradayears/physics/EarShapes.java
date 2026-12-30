package com.yellowfire.faradayears.physics;

/** Shared shell dimensions/profiles; legacy shapes 0-4 retain their old geometry. */
public final class EarShapes {
    public static final int MAX_SHAPE=15;
    private EarShapes() {}
    public static int clamp(int shape) { return Math.max(0,Math.min(MAX_SHAPE,shape)); }
    // 16 is an internal tiger-only shell, never persisted as a GUI shape.
    public static int effective(int shape,int species) {
        int s=clamp(shape);
        return s==11 && (species==4 || species==22) ? 16 : s;
    }
    public static int baseRoll(int shape) { return shape==16 ? 3 : shape==3 ? -5 : 3; }
    public static double height(int s) {
        if (s==16) return .170;
        switch(clamp(s)) {
            case 3:return .62; case 4:return .27; case 2:return .38;
            case 5:return .38; case 6:return .15; case 7:return .34;
            case 8:return .19; case 9:return .24; case 10:return .31;
            case 11:return .23; case 12:return .36; case 13:return .58;
            case 14:return .24; case 15:return .29; default:return .34;
        }
    }
    public static double width(int s) {
        if (s==16) return .108;
        switch(clamp(s)) {
            case 3:return 1.04*.101; case 4:return 1.04*.115; case 2:return 1.04*.127;
            case 5:return .130; case 6:return .085; case 7:return .112;
            case 8:return .115; case 9:return .15; case 10:return .125;
            case 11:return .125; case 12:return .090; case 13:return .100;
            case 14:return .140; case 15:return .105; default:return 1.04*.140;
        }
    }
    public static double profile(int shape,double t) {
        int s=shape==16 ? 16 : clamp(shape); t=Math.max(0.0,Math.min(1.0,t));
        if(s<=4) {
            double z=unit((t-.68)/.32);
            return s==4 ? Math.sqrt(Math.max(.002,1.0-t*t))
                    : Math.max(.008,Math.pow(1.0-t,.70-.20*z)*(.93+.10*Math.sin(Math.PI*t)));
        }
        if(s==5 || s==12 || s==13) {
            double q=(t-.48)/.52; // long leaf with a rounded end
            return Math.sqrt(Math.max(.0002,1.0-q*q));
        }
        if(s==6 || s==8 || s==9 || s==11 || s==16) return Math.sqrt(Math.max(.0002,1.0-t*t));
        return Math.max(.008,Math.pow(1.0-t,s==14?.75:1.0));
    }
    private static double unit(double x) { double t=Math.max(0,Math.min(1,x));return t*t*(3-2*t); }
}
