package de.coldessential;

import java.util.*;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public class PackScreen extends ListScreen {
    private static final String[] CATS = {"", "crystal", "obsidian", "pearl", "apple", "anchor", "glowstone",
            "mace", "totem", "fire", "sky", "hotbar", "font"};
    private static final String[] NAMES = {"Alle meine Packs", "End Crystal", "Obsidian", "Perle", "Gapple", "Anchor", "Glowstone",
            "Mace", "Totem", "Feuer", "Himmel", "Hotbar", "Schrift"};
    private int category;
    public PackScreen() { super("Packs"); }

    // Falls die Sammel-ZIP selbst im Ordner liegt: automatisch auspacken
    private void unpack() {
        var dir = client.getResourcePackDir();
        var bundle = dir.resolve("cold-packs-sortiert.zip");
        if (!java.nio.file.Files.exists(bundle)) return;
        try (var zip = new java.util.zip.ZipInputStream(java.nio.file.Files.newInputStream(bundle))) {
            for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
                if (!e.getName().startsWith("cold-") || e.getName().contains("/") || e.getName().contains("\\")) continue;
                var target = dir.resolve(e.getName());
                if (!java.nio.file.Files.exists(target)) java.nio.file.Files.copy(zip, target);
            }
        } catch (java.io.IOException ex) {
            System.err.println("Cold Essential: Packs nicht entpackt: " + ex);
        }
    }

    private static final String[] MATCH = {"", "end_crystal", "obsidian", "ender_pearl", "golden_apple", "respawn_anchor",
            "glowstone", "/mace", "totem", "fire_[01]|soul_fire", "/sky/|environment/", "hotbar", "/font/"};

    private void split() {
        var dir = client.getResourcePackDir();
        try (var files = java.nio.file.Files.list(dir)) {
            for (var file : files.filter(f -> f.toString().endsWith(".zip") && !f.getFileName().toString().startsWith("cold-")).toList()) {
                try (var zip = new java.util.zip.ZipFile(file.toFile())) {
                    String name = file.getFileName().toString().replace(".zip", "").toLowerCase().replaceAll("[^a-z0-9]+", "-");
                    for (int i = 1; i < CATS.length; i++) {
                        var target = dir.resolve("cold-" + CATS[i] + "__" + name + ".zip");
                        if (java.nio.file.Files.exists(target)) continue;
                        var pattern = java.util.regex.Pattern.compile(MATCH[i]);
                        var hits = zip.stream().filter(e -> !e.isDirectory() && e.getName().contains("assets/")
                                && pattern.matcher(e.getName()).find()).toList();
                        if (hits.isEmpty()) continue;
                        var all = new ArrayList<java.util.zip.ZipEntry>(hits);
                        for (String meta : new String[] {"pack.mcmeta", "pack.png"})
                            if (zip.getEntry(meta) != null) all.add(zip.getEntry(meta));
                        try (var out = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(target))) {
                            for (var e : all) {
                                out.putNextEntry(new java.util.zip.ZipEntry(e.getName()));
                                try (var in = zip.getInputStream(e)) { in.transferTo(out); }
                                out.closeEntry();
                            }
                        }
                    }
                } catch (java.io.IOException ex) {
                    System.err.println("Cold Essential: Pack nicht lesbar: " + file + " " + ex);
                }
            }
        } catch (java.io.IOException ex) {
            System.err.println("Cold Essential: " + ex);
        }
    }

    protected void header(int l, int t) {
        unpack();
        split();
        button("Ordner öffnen", l + 90, t + 188, 110, () -> net.minecraft.util.Util.getOperatingSystem().open(client.getResourcePackDir()));
        button("Kategorie: " + NAMES[category] + "  ▶", l + 60, t + 18, 180, () -> {
            category = (category + 1) % CATS.length;
            scroll = 0;
            clearAndInit();
        });
    }

    protected List<Row> rows() {
        var manager = client.getResourcePackManager();
        manager.scanPacks();
        // Alle eigenen Packs, beliebig kombinierbar; das zuletzt angeklickte liegt oben
        String prefix = category == 0 ? "file/" : "file/cold-" + CATS[category] + "__";
        var ids = manager.getIds().stream().filter(id -> id.startsWith(prefix) && (category != 0 || !id.startsWith("file/cold-"))).sorted().toList();
        List<Row> out = new ArrayList<>();
        for (String id : ids) {
            boolean on = manager.getEnabledIds().contains(id);
            String shown = id.substring("file/".length()).replace(".zip", "").replace("cold-", "").replace("__", ": ");
            out.add(new Row((on ? "§a✔ " : "") + shown, new ItemStack(Items.PAPER), () -> {
                if (on) manager.disable(id);
                else {
                    if (category != 0) ids.forEach(manager::disable); // pro Teil nur eine Textur
                    manager.enable(id);
                }
                client.options.refreshResourcePacks(manager);
            }));
        }
        if (out.isEmpty()) out.add(new Row("Keine Packs: über Ordner öffnen hineinlegen", new ItemStack(Items.BARRIER), () -> {}));
        return out;
    }
}
