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
            case 4: case 22: r=0.17 - 0.035*t; break; // both tiger coats share the same anatomy
            case 5: r=0.16 + 0.10*Math.sin(Math.PI*t) - 0.05*t; break; // rabbit pom
            case 6: r=0.13 - 0.05*t; break; // deer: short tapered
            case 7: r=0.11 - 0.04*t; break; // horse dock
            case 8: r=0.18 + 0.03*Math.sin(Math.PI*t) - 0.07*t; break; // bear stub
            case 9: r=0.19 - 0.05*t + 0.03*Math.sin(Math.PI*t); break; // raccoon brush
            case 10: r=0.17 + 0.14*Math.sin(Math.PI*t) - 0.07*t; break; // squirrel plume
            case 11: r=0.17 - 0.09*t + 0.02*Math.sin(Math.PI*t); break; // dog
            case 12: r=0.10 - 0.04*t; break; // cow
            case 13: r=0.13 - 0.045*t; break; // goat
            case 14: r=0.16 + 0.08*Math.sin(Math.PI*t) - 0.05*t; break; // sheep
            case 15: r=0.095 - 0.045*t; break; // pig
            case 16: r=0.115 - 0.055*t; break; // lion
            case 17: r=0.18 + 0.03*Math.sin(Math.PI*t) - 0.07*t; break; // panda
            case 18: r=0.18 - 0.10*t; break; // otter
            case 19: r=0.095 - 0.055*t; break; // mouse
            case 20: r=0.14 + 0.10*Math.sin(Math.PI*t) - 0.05*t; break; // beaver
            case 21: r=0.11 - 0.05*t; break; // boar
            default: return -1.0;
        }
        return Math.max(0.045,Math.min(0.38,r*Math.max(0.2,Math.min(2.5,scale))));
    }
}
