import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.io.*;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlParser;
import org.apache.maven.artifact.versioning.*;

class VerifyRelease {
    static void check(boolean ok, Object info) {
        if (!ok) throw new AssertionError(info);
    }
    static void range(String spec,String min,String low,String high,boolean exact) throws Exception {
        var range=VersionRange.createFromVersionSpec(spec);
        check(spec.equals("["+min+(exact?"]":",)")),spec);
        check(range.containsVersion(new DefaultArtifactVersion(min)),spec);
        check(!range.containsVersion(new DefaultArtifactVersion(low)),low);
        check(range.containsVersion(new DefaultArtifactVersion(high))!=exact,high);
    }
    public static void main(String[] args) throws Exception {
        for(String row:List.of("1201 1.20.1 47 47.3.0 47.2.99 47.4.32","1211 1.21.1 4 21.1.69 21.1.68 21.1.238",
                "2612 26.1.2 11 26.1.2.130 26.1.2.129 26.1.2.131","263 26.3 12 26.3.0.119 26.3.0.118 26.3.0.120")) {
            var data=row.split(" ");
            String mc=data[1], loader=data[0].equals("1201")?"forge":"neoforge";
            for(String suffix:loader.equals("forge")?List.of("-all",""):List.of("")) {
                var jar=Path.of("../LanguageReload-"+data[0]+"/build/libs/languagereload-"+loader+"-"+mc+"-2.0.1"+suffix+".jar");
                try(var zip=new ZipFile(jar.toFile())) {
                    var entry=zip.getEntry("META-INF/"+(loader.equals("forge")?"":"neoforge.")+"mods.toml");
                    var cfg=new TomlParser().parse(new InputStreamReader(zip.getInputStream(entry),java.nio.charset.StandardCharsets.UTF_8));
                    Config mod=cfg.<List<Config>>get("mods").getFirst();
                    check("languagereload".equals(mod.get("modId")),jar);
                    check("2.0.1".equals(mod.get("version")),jar);
                    check("Kaguya154".equals(mod.get("authors")),jar);
                    range(cfg.get("loaderVersion"),data[2],"1","99",false);
                    List<Config> deps=cfg.get("dependencies.languagereload");
                    var ranges=new HashMap<String,String>();
                    for(Config dep:deps)ranges.put(dep.get("modId"),dep.get("versionRange"));
                    range(ranges.get("minecraft"),mc,"1.0","99.0",true);
                    range(ranges.get(loader),data[3],data[4],data[5],false);
                    check(zip.stream().noneMatch(e->e.getName().matches(".*(headless|SearchTest|SearchSmoke).*|^(dev/emi|mezz/jei|me/shedaniel)/.*")),jar);
                    check(zip.getEntry("languagereload.mixins.json")!=null,jar);
                    if(mc.startsWith("26."))check(zip.getEntry("META-INF/LICENSE-Jerozgen")!=null && zip.getEntry("META-INF/LICENSE")!=null,jar);
                    System.out.println("PASS "+jar.getFileName()+" "+cfg.get("loaderVersion")+" "+ranges);
                }
            }
        }
    }
}
