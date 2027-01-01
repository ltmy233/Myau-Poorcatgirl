package meowtils.furiahvisuals.zh;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;

public final class ZhFaces {
    static final String[] families = new String[]{
        "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Noto Sans CJK SC", "Source Han Sans SC", "WenQuanYi Micro Hei", "Dialog"
    };

    public static String[] order(String[] var0) {
        LinkedHashSet var1 = new LinkedHashSet<>(Arrays.asList(families));
        Collections.addAll(var1, var0);
        return (String[])var1.toArray(new String[0]);
    }
}
