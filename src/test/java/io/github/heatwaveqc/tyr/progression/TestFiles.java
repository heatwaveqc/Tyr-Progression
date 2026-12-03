package io.github.heatwaveqc.tyr.progression;

import java.nio.file.Path;

/** Explicit source fixture roots, independent of the NeoForge launcher's working directory. */
public final class TestFiles {
    private TestFiles(){}
    private static Path root(String property){
        String value=System.getProperty(property);
        if(value==null||value.isBlank())throw new IllegalStateException("Missing test root: "+property);
        Path path=Path.of(value);
        if(!path.isAbsolute())throw new IllegalStateException("Test root must be absolute: "+property);
        return path;
    }
    public static Path source(String path){return root("tyr.progression.test.root").resolve(path);}
    public static Path processed(String path){return root("tyr.progression.test.resources").resolve(path);}
}
