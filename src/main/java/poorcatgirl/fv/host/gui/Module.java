package poorcatgirl.fv.host.gui;

/**
 * Reconstruction stub. Base class for a host-client module entry: an id, a
 * display name, a description, a tooltip line and an optional action button.
 * The real class lives inside the meowtils loader.
 */
public class Module {
    private final String id;
    private final String name;
    private final String description;
    private String tooltipText;

    public Module(String id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    public String getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        return this.description;
    }

    public Module tooltip(String text) {
        this.tooltipText = text;
        return this;
    }

    public String getTooltip() {
        return this.tooltipText;
    }

    /**
     * Adds an action button to this module's page in the host GUI.
     *
     * @param label  button caption
     * @param weight relative width of the button row
     * @param action callback invoked when the button is pressed
     */
    public void button(String label, float weight, Runnable action) {
    }

    public void onEnable() {
    }

    public void onDisable() {
    }
}
