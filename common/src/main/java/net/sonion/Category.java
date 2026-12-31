package net.sonion;

public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), RENDER("Render"), WORLD("World"), MISC("Misc");

    public final String title;

    Category(String title) { this.title = title; }
}
