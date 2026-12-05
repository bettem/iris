package com.github.bettem.iris.domain.id;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record PasteName(String value) {

    public PasteName {
        Objects.requireNonNull(value);

        if (value.isBlank()) {
            throw new IllegalArgumentException("Paste Name cannot be empty");
        }
    }

    private static final String[] ADJECTIVES = {
            "Happy", "Swift", "Blue", "Quiet", "Brave",
            "Clever", "Fuzzy", "Cosmic", "Golden", "Lucky",
            "Gentle", "Mighty", "Sunny", "Rapid", "Chill",
            "Nimble", "Witty", "Jolly", "Magic", "Fresh",
            "Bright", "Wild", "Calm", "Bold", "Silver",
            "Crisp", "Tiny", "Grand", "Rusty", "Mellow",
            "Fancy", "Dizzy", "Bouncy", "Sleepy", "Jazzy",
            "Fierce", "Curious", "Daring", "Lively", "Frosty",
            "Toasty", "Peppy", "Cosy", "Cheery", "Silly",
            "Noble", "Snappy", "Dreamy", "Zesty", "Misty",
            "Rapid", "Velvet", "Sunny", "Amber", "Coral",
            "Arctic", "Breezy", "Clever", "Dapper", "Eager",
            "Electric", "Feisty", "Giddy", "Humble", "Icy",
            "Jumpy", "Keen", "Lazy", "Lunar", "Merry",
            "Neat", "Ocean", "Polished", "Quirky", "Royal",
            "Spicy", "Tidy", "Urban", "Vivid", "Wavy",
            "Xenial", "Young", "Zippy", "Autumn", "Bubbly",
            "Copper", "Dewy", "Fluffy", "Grumpy", "Hasty",
            "Ivory", "Mellow", "Plucky", "Quaint", "Rosy",
            "Smoky", "Twisty", "Warm", "Woolly", "Zen"
    };

    private static final String[] NOUNS = {
            "Otter", "Panda", "Tiger", "Falcon", "Koala",
            "Badger", "Rabbit", "Dragon", "Monkey", "Dolphin",
            "Penguin", "Fox", "Eagle", "Beaver", "Raven",
            "Wolf", "Bear", "Moose", "Llama", "Puffin",
            "Gecko", "Wombat", "Ferret", "Bison", "Lynx",
            "Cobra", "Turtle", "Parrot", "Walrus", "Meerkat",
            "Gopher", "Hamster", "Jaguar", "Leopard", "Giraffe",
            "Zebra", "Hedgehog", "Squirrel", "Flamingo", "Kangaroo",
            "Platypus", "Raccoon", "Seahorse", "Pelican", "Mantis",
            "Toucan", "Lemur", "Donkey", "Yak", "Chinchilla",
            "Antelope", "Armadillo", "Badger", "Butterfly", "Camel",
            "Cardinal", "Cheetah", "Chicken", "Cricket", "Crow",
            "Deer", "Dingo", "Echidna", "Falcon", "Finch",
            "Gazelle", "Gorilla", "Heron", "Iguana", "Jackal",
            "Kestrel", "Kingfisher", "Kiwi", "Lobster", "Lizard",
            "Marmot", "Narwhal", "Newt", "Ocelot", "Orca",
            "Osprey", "Oyster", "Panther", "Peacock", "Quail",
            "Robin", "Salmon", "Seal", "Shark", "Sloth",
            "Stingray", "Stork", "Swan", "Tapir", "Viper",
            "Weasel", "Whale", "Yak", "Yabby", "Crane"
    };

    private static final SecureRandom RANDOM = new SecureRandom();

    public static PasteName generate() {
        String adjective = ADJECTIVES[RANDOM.nextInt(ADJECTIVES.length)];
        String noun = NOUNS[RANDOM.nextInt(NOUNS.length)];

        return new PasteName(adjective.toLowerCase(Locale.ROOT) + "-" + noun.toLowerCase(Locale.ROOT));
    }
}