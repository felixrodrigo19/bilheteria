package io.github.felixrodrigo19.reserva.service.adapters.outbound.mapper;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public record EventSearchTerm(String tsQuery, String likePattern) {
    private static final Pattern SEPARATPRS = Pattern.compile("[^\\p{L}\\p{N}]+");

    public static EventSearchTerm from(String text) {
        List<String> tokens = text == null ? List.of() : SEPARATPRS.splitAsStream(text).filter(t -> !t.isEmpty()).toList();
        if (tokens.isEmpty()) {
            return new EventSearchTerm(null, null);
        }

        return new EventSearchTerm(
                tokens.stream().map(t -> t + ":*").collect(Collectors.joining(" & ")),
                "%" + String.join("%", tokens) + "%"
        );
    }
}
