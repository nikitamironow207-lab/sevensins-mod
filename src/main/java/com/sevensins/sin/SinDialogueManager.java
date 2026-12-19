package com.sevensins.sin;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SinDialogueManager {
    private static final Map<UUID, Long> COOLDOWNS = new HashMap<>();

    private static final Map<SinType, Map<String, List<String>>> LINES = Map.of(
            SinType.PRIDE, Map.of(
                    "weak", List.of(
                            "Я не стану пачкать клинок об это ничтожество.",
                            "Убери от меня эту падаль. Найди достойного врага!",
                            "Моё лезвие создано для богов и чудовищ, а не для этого мусора."
                    ),
                    "worthy", List.of(
                            "Наконец-то достойный противник!",
                            "Преклони колени перед величием!"
                    )
            ),
            SinType.WRATH, Map.of(
                    "rage", List.of(
                            "КРОВЬ! КРУШИ ИХ ВСЕХ!",
                            "НЕ ОСТАНАВЛИВАЙСЯ! БЕЙ, ПОКА ОНИ ДВИГАЮТСЯ!",
                            "ВСЕ ОНИ ВРАГИ! УНИЧТОЖЬ!"
                    )
            ),
            SinType.GREED, Map.of(
                    "tax", List.of(
                            "Тебе хватит, ещё накопаешь. Это моё.",
                            "Налог на добычу. Не жадничай!",
                            "Блестяшка... Моя прелесть!"
                    ),
                    "steal", List.of(
                            "Раз ты ленишься копать, я возьму плату из твоих карманов.",
                            "Мне скучно. Пожалуй, я съем этот камушек из твоего рюкзака."
                    )
            ),
            SinType.ENVY, Map.of(
                    "jealous", List.of(
                            "Зачем тебе эта жалкая железка, когда есть Я?!",
                            "Не смей брать в руки другое оружие!",
                            "Я сломаю каждую твою игрушку, пока не останусь один."
                    )
            ),
            SinType.SLOTH, Map.of(
                    "sleepy", List.of(
                            "*Зевает*... Обязательно махать мной прямо сейчас?..",
                            "Слишком тяжело... Давай потом...",
                            "Ещё пять минуточек... и я усну..."
                    ),
                    "relapse", List.of(
                            "Всё, с меня хватит. Я спать. Вскопай 10 грядок, если понадоблюсь."
                    )
            ),
            SinType.LUST, Map.of(
                    "close", List.of(
                            "Ммм, подойди ещё ближе... Я люблю, когда мы рядом.",
                            "Какое прекрасное попадание в упор!",
                            "Боль и близость — идеальное сочетание."
                    ),
                    "far", List.of(
                            "Слишком далеко... Я так не чувствую твоего тепла."
                    ),
                    "hurt", List.of(
                            "Ах! Ещё... мне нравится этот вкус боя!"
                    )
            ),
            SinType.GLUTTONY, Map.of(
                    "eat", List.of(
                            "ЕЩЁ! Я ВСЁ ЕЩЁ ГОЛОДЕН!",
                            "Вкуснотища! Давай ещё ресурсов!",
                            "Уф... кажется, я немного объелся..."
                    )
            )
    );

    public static void speak(ServerPlayerEntity player, SinType sin, String trigger, boolean bypassCooldown) {
        long now = player.getWorld().getTime();
        long last = COOLDOWNS.getOrDefault(player.getUuid(), 0L);
        if (!bypassCooldown && now - last < 80) return;

        Map<String, List<String>> sinLines = LINES.get(sin);
        if (sinLines == null || !sinLines.containsKey(trigger)) return;

        List<String> pool = sinLines.get(trigger);
        String line = pool.get(player.getRandom().nextInt(pool.size()));

        COOLDOWNS.put(player.getUuid(), now);
        Text prefix = Text.literal("[").append(Text.translatable("sin.sevensins." + sin.asString())).append("§f] §7§o");
        player.sendMessage(prefix.copy().append(line), false);
        player.getWorld().playSound(null, player.getBlockPos(), SoundEvents.ENTITY_EVOKER_AMBIENT, SoundCategory.PLAYERS, 0.5f, 1.3f);
    }
}