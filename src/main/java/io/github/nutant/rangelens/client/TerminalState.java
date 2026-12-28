package io.github.nutant.rangelens.client;

import io.github.nutant.rangelens.network.Result;
import io.github.nutant.rangelens.network.StoredItem;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;

/** One snapshot per screen, discarded when the screen closes. */
final class TerminalState {

    private final ArrayList<Entry> entries = new ArrayList<>();
    private final ArrayList<Entry> matches = new ArrayList<>();
    private static final Comparator<Entry> COUNT = Comparator.comparingLong(e -> e.item.amount());
    private static final Comparator<Entry> NAME = Comparator.comparing(Entry::name);
    private static final Term[] NO_TERMS = {};
    private Term[] terms = NO_TERMS;
    private Comparator<Entry> order = COUNT.reversed();
    private boolean complete;

    void clear() {
        entries.clear();
        matches.clear();
        complete = false;
    }

    void receive(Result result) {
        if (result.reset()) clear();
        entries.ensureCapacity(entries.size() + result.items().size());
        for (StoredItem item : result.items()) entries.add(new Entry(item));
        complete = result.last();
        if (complete) rebuild();
    }

    void filter(String query) {
        String normalized = query.strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) terms = NO_TERMS;
        else {
            String[] words = normalized.split("\\s+");
            terms = new Term[words.length];
            for (int i = 0; i < words.length; i++) terms[i] = Term.parse(words[i]);
        }
        if (complete) rebuild();
    }

    void sort(boolean byName, boolean ascending) {
        order = byName ? NAME : COUNT;
        if (!ascending) order = order.reversed();
        if (complete) matches.sort(order);
    }

    private void rebuild() {
        matches.clear();
        matches.ensureCapacity(entries.size());
        for (Entry entry : entries) if (entry.matches(terms)) matches.add(entry);
        matches.sort(order);
    }

    boolean complete() {
        return complete;
    }

    int size() {
        return matches.size();
    }

    Entry at(int index) {
        return matches.get(index);
    }

    private enum Field {
        NAME_OR_ID,
        MOD,
        TAG
    }

    private record Term(Field field, String value) {

        static Term parse(String word) {
            if (word.startsWith("@")) return new Term(Field.MOD, word.substring(1));
            if (word.startsWith("#")) return new Term(Field.TAG, word.substring(1));
            if (word.startsWith("tag:")) return new Term(Field.TAG, word.substring(4));
            return new Term(Field.NAME_OR_ID, word);
        }
    }

    static final class Entry {

        final StoredItem item;
        private String name, id;
        private ResourceLocation key;
        private String[] tags;
        private Component total;
        private String label;

        Entry(StoredItem item) {
            this.item = item;
        }

        String name() {
            if (name == null) name = item.stack().getHoverName().getString().toLowerCase(Locale.ROOT);
            return name;
        }

        boolean matches(Term[] terms) {
            if (terms.length == 0) return true;
            if (key == null) {
                key = ForgeRegistries.ITEMS.getKey(item.stack().getItem());
                id = key.toString();
            }
            for (Term term : terms) {
                boolean match = switch (term.field) {
                    case MOD -> key.getNamespace().contains(term.value);
                    case TAG -> hasTag(term.value);
                    case NAME_OR_ID -> id.contains(term.value) || name().contains(term.value);
                };
                if (!match) return false;
            }
            return true;
        }

        private boolean hasTag(String part) {
            if (tags == null) tags = item.stack().getTags().map(tag -> tag.location().toString()).toArray(String[]::new);
            for (String tag : tags) if (tag.contains(part)) return true;
            return false;
        }

        Component total() {
            if (total == null) total = new net.minecraft.network.chat.TranslatableComponent("screen.rangelens.total", item.amount());
            return total;
        }

        String label() {
            if (label == null) label = formatAmount(item.amount());
            return label;
        }

        private static String formatAmount(long amount) {
            int unit = 0;
            while (amount >= 1000) {
                amount /= 1000;
                unit++;
            }
            return unit == 0 ? Long.toString(amount) : Long.toString(amount) + "KMGTPE".charAt(unit - 1);
        }
    }
}
