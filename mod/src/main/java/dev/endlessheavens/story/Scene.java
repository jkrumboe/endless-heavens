package dev.endlessheavens.story;

import dev.endlessheavens.clan.Clan;
import dev.endlessheavens.clan.ClanMember;
import dev.endlessheavens.cultivation.Realm;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Somebody comes up to the player, says something and waits for an answer. The texts are in tools/saga.py. */
public final class Scene {
    /** What an answer costs or asks for. It is shown behind the answer. */
    record Need(Predicate<Act> met, Component label) {}
    record Choice(String id, Consumer<Act> effect, List<Need> needs, Predicate<Act> shown) {}

    public final String id;
    /** Skin of the speaker. */
    final String look;
    /** Chapter of the main story, or 0 for something that just happens in a city. */
    int chapter;
    Realm realm = Realm.BODY_TEMPERING;
    int weight = 4;
    boolean repeats;
    Predicate<Act> when = a -> true;
    @Nullable Function<Act, String> variant;
    /** For things that happen without anybody asking first. */
    @Nullable Consumer<Act> sudden;
    /** Only happens if something else calls for it. */
    boolean called;
    /** Whose affair it is, if it is about one of the great families. Null: nobody fits, so it does not happen. */
    @Nullable BiFunction<ServerPlayer, Saga.Spot, Clan> clan;
    /** Who speaks for that family. */
    @Nullable ClanMember.Role role;
    final List<Choice> choices = new ArrayList<>();
    final Map<String, Consumer<Act>> results = new LinkedHashMap<>();

    Scene(String id, String look) {
        this.id = id;
        this.look = look;
    }

    Scene chapter(int number, Realm realm) { chapter = number; this.realm = realm; return this; }
    Scene when(Predicate<Act> test) { when = test; return this; }
    Scene weight(int w) { weight = w; return this; }
    Scene repeats() { repeats = true; return this; }
    Scene called() { called = true; return this; }
    /** Told about a family that is picked anew every time. */
    Scene clan(ClanMember.Role role, BiFunction<ServerPlayer, Saga.Spot, Clan> pick) { this.role = role; clan = pick; return this; }
    Scene variant(Function<Act, String> v) { variant = v; return this; }
    Scene sudden(Consumer<Act> what) { sudden = what; return this; }

    /** One answer. What happens then is also a result with the same name. */
    Scene choice(String id, Consumer<Act> effect, Need... needs) { return choice(id, a -> true, effect, needs); }
    /** An answer that not everybody sees. */
    Scene choice(String id, Predicate<Act> shown, Consumer<Act> effect, Need... needs) {
        choices.add(new Choice(id, effect, List.of(needs), shown));
        results.put(id, effect);
        return this;
    }
    Scene result(String id, Consumer<Act> effect) { results.put(id, effect); return this; }

    public Component speaker() { return Component.translatable("saga.endlessheavens." + id + ".who"); }
    Component speaker(@Nullable Clan c) { return role == null || c == null ? speaker() : ClanMember.title(c, role); }
    String look(@Nullable Clan c) { return role == null || c == null ? look : ClanMember.skin(c, role, 0); }
    public String key(String part) { return "saga.endlessheavens." + id + "." + part; }
    public boolean isMain() { return chapter > 0; }
    public List<String> choiceIds() { return choices.stream().map(Choice::id).toList(); }
    public java.util.Set<String> resultIds() { return results.keySet(); }
}
