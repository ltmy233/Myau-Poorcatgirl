package poorcatgirl.fv.host.handler.command;

import java.util.Collections;
import java.util.List;

/**
 * Reconstruction stub. Base class for a client-side chat command handled by the
 * host client, mirroring the vanilla {@code ICommand} shape.
 */
public abstract class ClientCommand {
    protected ClientCommand() {
    }

    public abstract String getName();

    String getCommandUsage() {
        return "/" + this.getName();
    }

    public List<String> getAliases() {
        return Collections.emptyList();
    }

    public abstract void process(String[] args);
}
