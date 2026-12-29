package de.coldessential;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] NAMES = {"Drop Protection", "Größen", "Cosmetics", "Inventar", "Designs", "Packs", "Sounds", "Freunde", "Mod an/aus"};
    private final ItemStack[] icons = {new ItemStack(Items.SHIELD), new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.ELYTRA),
            new ItemStack(Items.CHEST), new ItemStack(Items.PAINTING), new ItemStack(Items.BOOK), new ItemStack(Items.NOTE_BLOCK),
            new ItemStack(Items.PLAYER_HEAD), new ItemStack(Items.LEVER)};

    public MenuScreen() {
        super(Text.literal("Cold Essential"));
    }

    private static int scroll; // erste sichtbare Reihe, bleibt beim Zurückkommen erhalten

    private int x(int i) { return width / 2 - 149 + (i % 3) * 101; }
    private int y(int i) { return height / 2 - 66 + (i / 3 - scroll) * 82; }
    private boolean visible(int i) { return i / 3 >= scroll && i / 3 < scroll + 2; }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int rows = (NAMES.length + 2) / 3;
        scroll = Math.max(0, Math.min(rows - 2, scroll - (int) Math.signum(vertical)));
        clearAndInit();
        return true;
    }

    @Override
    protected void init() {
        var code = new net.minecraft.client.gui.widget.TextFieldWidget(textRenderer, width / 2 + 86, height / 2 - 106, 70, 16, Text.literal("Creator Code"));
        code.setMaxLength(16);
        code.setText(Config.data.creatorCode);
        code.setPlaceholder(Text.literal("Creator Code"));
        code.setChangedListener(v -> {
            Config.data.creatorCode = v;
            Config.save();
        });
        addDrawableChild(code);
        for (int i = 0; i < NAMES.length; i++) {
            if (!visible(i)) continue;
            int n = i;
            addSelectableChild(ButtonWidget.builder(Text.literal(NAMES[i]), btn -> open(n)).dimensions(x(i), y(i), 96, 76).build());
        }
    }

    private void open(int n) {
        switch (n) {
            case 0 -> client.setScreen(new DropScreen());
            case 1 -> client.setScreen(new SizeScreen());
            case 2 -> client.setScreen(new CosmeticScreen());
            case 3 -> client.setScreen(new InvScreen());
            case 4 -> client.setScreen(new DesignScreen());
            case 5 -> client.setScreen(new PackScreen());
            case 6 -> client.setScreen(new SoundScreen());
            case 7 -> client.setScreen(new FriendScreen());
            default -> {
                Config.data.enabled = !Config.data.enabled;
                Config.save();
            }
        }
    }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        Backgrounds.window(c, width, height, Config.data.theme);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        if (Config.data.creatorCode.equalsIgnoreCase("itzzrealcold"))
            c.drawTextWithShadow(textRenderer, client.player.getName().getString() + " §b§l+", width / 2 + 86, height / 2 - 72, 0xFFFFFFFF);
        DropScreen.title(c, width / 2 - 83, height / 2 - 90);
        for (int i = 0; i < NAMES.length; i++) {
            if (!visible(i)) continue;
            boolean hover = mouseX >= x(i) && mouseX < x(i) + 96 && mouseY >= y(i) && mouseY < y(i) + 76;
            DropScreen.box(c, x(i), y(i), 96, 76, hover ? 0xFF7FD4FF : 0x803A4668);
            DropScreen.box(c, x(i) + 1, y(i) + 1, 94, 74, 0x901D2540);
            c.drawItem(icons[i], x(i) + 40, y(i) + 20);
            String label = i == 8 ? (Config.data.enabled ? "§aMod: AN" : "§cMod: AUS") : NAMES[i];
            c.drawCenteredTextWithShadow(textRenderer, label, x(i) + 48, y(i) + 52, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
