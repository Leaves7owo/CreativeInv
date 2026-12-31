package dev.timeyea.creativeinv.client;

import dev.timeyea.creativeinv.core.widget.popup.Popups;
import dev.timeyea.creativeinv.menu.client.creative.CreativeConfig;
import dev.timeyea.creativeinv.menu.client.creative.CreativeGroupsConfig;
import dev.timeyea.creativeinv.menu.client.creative.CreativeSettingsPanel;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Forge config screen, reachable from the Mods list config button. It reuses the
 * same {@link CreativeSettingsPanel} as the in-game creative screen, so the
 * control order, compact stepper layout, sidebar width slider and popup pickers
 * stay identical in both places.
 */
public final class CreativeConfigScreen extends Screen {
    private final Screen parent;
    private final CreativeSettingsPanel panel;

    public CreativeConfigScreen(Screen parent) {
        super(Component.translatable("creativeinv.config.title"));
        this.parent = parent;
        this.panel = new CreativeSettingsPanel(null, this::closeScreen);
    }

    @Override
    protected void init() {
        Popups.closeAll();
        this.panel.open();
    }

    @Override
    public void removed() {
        Popups.closeAll();
        CreativeConfig.flush();
        CreativeGroupsConfig.flush();
        super.removed();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        this.panel.render(g, this.font, mouseX, mouseY, this.width, this.height, 0, 0, CreativeConfig.sidebarWidth());
        Popups.render(g, mouseX, mouseY, partialTick, this.width, this.height);
    }

    @Override
    public void onClose() {
        this.closeScreen();
    }

    private void closeScreen() {
        Popups.closeAll();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (Popups.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (this.panel.mouseClicked(mouseX, mouseY, button, this.width, this.height)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (Popups.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        if (this.panel.mouseReleased(mouseX, mouseY, button, this.width, this.height)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (Popups.mouseDragged(mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        if (this.panel.mouseDragged(mouseX, mouseY, button, this.width, this.height)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (Popups.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (this.panel.mouseScrolled()) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (Popups.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (this.panel.keyPressed(keyCode)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (Popups.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }
}
