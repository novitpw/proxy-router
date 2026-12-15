package dev.novit.mods.proxyrouter.config;

public sealed interface RouteChoice permits Route, RouteChoice.Profile {
    record Profile(String name) implements RouteChoice {
        public static final int MAX_LENGTH = 48;

        public Profile {
            if (!validName(name)) {
                throw new IllegalArgumentException("Invalid proxy profile name");
            }
        }

        public static boolean validName(String name) {
            return !name.isBlank() && name.equals(name.strip()) && name.length() <= MAX_LENGTH
                    && name.chars().noneMatch(Character::isISOControl);
        }
    }
}
