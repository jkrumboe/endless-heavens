package dev.endlessheavens.sect;

import dev.endlessheavens.network.Network;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Conversations. The server keeps the page, the client only shows it and says which answer was picked. */
public final class Dialogue {
    private static final Map<ServerPlayer, Session> OPEN = new WeakHashMap<>();

    private Dialogue() {}

    /** The action returns the next page, or null to end the conversation. */
    public record Option(Component text, boolean enabled, ItemStack icon, Function<ServerPlayer, Page> action) {}

    public static final class Page {
        final Component text;
        final List<Option> options = new ArrayList<>();

        public Page(Component text) { this.text = text; }

        /** Text from the language files. */
        public static Page of(String key, Object... args) { return new Page(Component.translatable("dialogue.endlessheavens." + key, args)); }

        public Page option(Component text, boolean enabled, Function<ServerPlayer, Page> action) {
            return option(text, enabled, ItemStack.EMPTY, action);
        }

        /** With an item in front, whose tooltip can be read. */
        public Page option(Component text, boolean enabled, ItemStack icon, Function<ServerPlayer, Page> action) {
            options.add(new Option(text, enabled, icon, action));
            return this;
        }

        public Page option(String key, Function<ServerPlayer, Page> action) {
            return option(Component.translatable("dialogue.endlessheavens." + key), true, action);
        }

        public Page leave() { return option("option.leave", p -> null); }
    }

    private record Session(@Nullable LivingEntity speaker, Component name, Page page) {}

    /** The speaker can be null, for example for a letter. */
    public static void open(ServerPlayer player, @Nullable LivingEntity speaker, Component name, Page page) {
        OPEN.put(player, new Session(speaker, name, page));
        int enabled = 0;
        for (int i = 0; i < page.options.size(); i++) if (page.options.get(i).enabled) enabled |= 1 << i;
        Network.send(player, new Network.DialoguePayload(speaker == null ? -1 : speaker.getId(), name, page.text,
                page.options.stream().map(Option::text).toList(), enabled, page.options.stream().map(Option::icon).toList()));
    }

    public static void choose(ServerPlayer player, int index) {
        Session s = OPEN.remove(player);
        if (s == null || index < 0 || index >= s.page.options.size() || !s.page.options.get(index).enabled) return;
        if (s.speaker != null && (!s.speaker.isAlive() || s.speaker.distanceToSqr(player) > 100)) return;
        Page next = s.page.options.get(index).action.apply(player);
        if (next != null) open(player, s.speaker, s.name, next);
    }

    public static boolean isOpen(ServerPlayer player) { return OPEN.containsKey(player); }

    /** For tests: what the player is reading. */
    public static Component text(ServerPlayer player) { return OPEN.containsKey(player) ? OPEN.get(player).page.text : Component.empty(); }

    /** For tests: the answers on the page the player is looking at. */
    public static List<Option> options(ServerPlayer player) {
        Session s = OPEN.get(player);
        return s == null ? List.of() : s.page.options;
    }
}
