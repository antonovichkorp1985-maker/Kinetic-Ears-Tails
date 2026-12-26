package com.yellowfire.faradayears.physics;

/** Species-specific cross sections shared by client rendering and server collisions. */
public final class SpeciesGeometry {
    private SpeciesGeometry() {}
    public static double radius(int species, double t, double scale) {
        t=Math.max(0.0,Math.min(1.0,t));
        double r;
        switch(species) {
            case 1: r=0.17 + 0.13*Math.sin(Math.PI*t)*Math.sin(Math.PI*t) - 0.08*t; break; // fox plume
            case 2: r=0.24 - 0.14*t + 0.035*Math.sin(Math.PI*t); break; // wolf brush
            case 3: r=0.145 - 0.045*t; break; // cat
            case 4: r=0.17 - 0.035*t; break; // tiger, heavier feline
            case 5: r=0.16 + 0.10*Math.sin(Math.PI*t) - 0.05*t; break; // rabbit pom
            default: return -1.0;
        }
        return Math.max(0.045,Math.min(0.38,r*Math.max(0.2,Math.min(2.5,scale))));
    }
}
