package io.vpndetection.minecraft.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;

import io.vpndetection.minecraft.Sender;
import io.vpndetection.minecraft.Text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

final class VelocitySender implements Sender {
    // Core colors text with section signs, the 1.16 hex form included.
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private final CommandSource source;

    VelocitySender(CommandSource source) {
        this.source = source;
    }

    static Component component(String text) {
        return LEGACY.deserialize(text);
    }

    @Override
    public boolean hasPermission(String permission) {
        return source.hasPermission(permission);
    }

    @Override
    public void send(String text) {
        source.sendMessage(shown(text));
    }

    @Override
    public void sendLink(String text, String url) {
        source.sendMessage(shown(text).clickEvent(ClickEvent.openUrl(url)));
    }

    private Component shown(String text) {
        return component(source instanceof Player ? text : Text.forProxyConsole(text));
    }
}
