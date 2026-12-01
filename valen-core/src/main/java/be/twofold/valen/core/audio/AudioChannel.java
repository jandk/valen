package be.twofold.valen.core.audio;

public enum AudioChannel {
    FRONT_LEFT("FL"),
    FRONT_RIGHT("FR"),
    FRONT_CENTER("FC"),
    LOW_FREQUENCY("LFE"),
    BACK_LEFT("BL"),
    BACK_RIGHT("BR"),
    FRONT_LEFT_OF_CENTER("FLC"),
    FRONT_RIGHT_OF_CENTER("FRC"),
    BACK_CENTER("BC"),
    SIDE_LEFT("SL"),
    SIDE_RIGHT("SR"),
    TOP_CENTER("TC"),
    TOP_FRONT_LEFT("TFL"),
    TOP_FRONT_CENTER("TFC"),
    TOP_FRONT_RIGHT("TFR"),
    TOP_BACK_LEFT("TBL"),
    TOP_BACK_CENTER("TBC"),
    TOP_BACK_RIGHT("TBR"),
    ;

    private final String shortName;

    AudioChannel(String shortName) {
        this.shortName = shortName;
    }

    public String shortName() {
        return shortName;
    }
}
