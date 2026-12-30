package com.yellowfire.faradayears.appearance;

/** Stable identifiers for currently available tail profiles. Other part categories
 * can be added independently; this class does not claim they exist yet. */
public final class AppearancePartCatalog {
    private AppearancePartCatalog() {}
    private static final String[] TAILS = {"classic","fox","wolf","cat","tiger","bunny","deer","horse","bear","raccoon","squirrel","dog","cow","goat","sheep","pig","lion","panda","otter","mouse","beaver","boar"};
    public static int tailCount() { return TAILS.length; }
    public static String tailName(int profile) { return profile>=0 && profile<TAILS.length ? TAILS[profile] : "classic"; }
    public static String tailId(int profile) { return profile>=0 && profile<TAILS.length ? "faradayears:tail/"+TAILS[profile] : ""; }
    public static int tailProfile(String id) {
        for(int i=0;i<TAILS.length;i++) if(tailId(i).equals(id))return i;
        return -1;
    }
}
