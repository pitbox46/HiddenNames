package github.pitbox46.hiddennames.commands;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import github.pitbox46.hiddennames.HiddenNames;
import github.pitbox46.hiddennames.data.Animation;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.concurrent.CompletableFuture;

public class AnimationArgument implements SerializableArgument.ContextFree<Animation> {
    private static final Dynamic2CommandExceptionType INVALID_ANIMATION = new Dynamic2CommandExceptionType(
            (found, constants) -> Component.literal(String.format("Animation key must be one of %s, found %s", constants, found))
    );

    private AnimationArgument() {
    }

    public static final AnimationArgument INSTANCE = new AnimationArgument();
    public static final SerializableArgument.Type<AnimationArgument> TYPE = SerializableArgument.singletonType(INSTANCE);
    @Override
    public SerializableArgument.Type<AnimationArgument> type() {
        return TYPE;
    }
    public static ArgumentType<Animation> animationArgument() {
        return INSTANCE.toBrigadier();
    }

    @Override
    public Animation parse(StringReader reader) throws CommandSyntaxException {
        Identifier key = Identifier.read(reader);
        if (!HiddenNames.ANIMATION_REGISTRY.keySet().contains(key)) {
            throw INVALID_ANIMATION.create(key, HiddenNames.ANIMATION_REGISTRY.keySet().stream().map(Identifier::toString).toList());
        }
        return HiddenNames.ANIMATION_REGISTRY.getValue(key);
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {
        return SuggestionContext.suggest(HiddenNames.ANIMATION_REGISTRY.keySet().stream().map(Identifier::toString), builder);
    }

    @Override
    public Collection<String> getExamples() {
        return HiddenNames.ANIMATION_REGISTRY.keySet().stream().limit(5).map(Identifier::toString).toList();
    }
}
