package ir.naiolix.networkcore.libraries.gui;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class GuiTemplateRegistry {

    private final Map<GuiTemplateKey, GuiTemplate> templates;

    public GuiTemplateRegistry() {
        this.templates = new ConcurrentHashMap<>();
    }

    public void register(GuiTemplate template) {
        if (this.templates.putIfAbsent(template.key(), template) != null) {
            throw new IllegalStateException(
                "GUI template is already registered: " + template.key()
            );
        }
    }

    public Optional<GuiTemplate> find(GuiTemplateKey key) {
        return Optional.ofNullable(this.templates.get(key));
    }

    public void replace(GuiTemplate template) {
        this.templates.put(template.key(), template);
    }

    public void clear() {
        this.templates.clear();
    }
}
