package com.punchyhands.mixin;

import com.punchyhands.PunchyScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Кнопка настроек мода внизу экрана Esc -> Настройки. */
@Mixin(targets = "net.minecraft.client.gui.screens.options.OptionsScreen")
public abstract class OptionsScreenMixin extends Screen {
    protected OptionsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"), require = 0)
    private void punchyhands$addButton(CallbackInfo ci) {
        int w = 110;
        int x = Math.min(this.width / 2 + 105, this.width - w - 4);
        int y = this.height - 27;
        this.addRenderableWidget(Button.builder(Component.literal("Руки (FistFlow)"),
                b -> this.minecraft.setScreenAndShow(new PunchyScreen(this))).bounds(x, y, w, 20).build());
    }
}
