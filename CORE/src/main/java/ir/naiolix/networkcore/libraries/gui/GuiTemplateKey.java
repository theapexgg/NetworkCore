package ir.naiolix.networkcore.libraries.gui;

public record GuiTemplateKey(String core, String id) {

    public GuiTemplateKey {
        if (core == null || core.isBlank() || id == null || id.isBlank()) {
            throw new IllegalArgumentException("GUI template key values cannot be blank");
        }
    }
}
