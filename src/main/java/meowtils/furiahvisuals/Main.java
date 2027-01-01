package meowtils.furiahvisuals;

import meowtils.furiahvisuals.hook.Install;
import poorcatgirl.fv.host.extension.Extension;

public class Main {
    public static void init() {
        Extension.registerModule(new FuriahVisualsModule());
        Extension.registerEvent(new Install.Listener());
    }
}
