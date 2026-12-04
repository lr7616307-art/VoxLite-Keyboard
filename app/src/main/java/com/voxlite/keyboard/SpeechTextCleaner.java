package com.voxlite.keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class SpeechTextCleaner {
    private SpeechTextCleaner() {}

    static String clean(String raw, boolean startsNewSentence) {
        if (raw == null) return "";
        String text = raw.replace('\n', ' ').replace('\r', ' ').replace('\t', ' ').trim();
        text = text.replaceAll("\\s+", " ");
        if (text.isEmpty()) return "";

        text = removeRepeatedAdjacentPhrases(text);
        text = text.replaceAll("\\s+([,.;!?।॥])", "$1");
        text = text.replaceAll("([,;:])(?=\\S)", "$1 ");
        text = text.replaceAll("\\s{2,}", " ").trim();

        if (startsNewSentence && !text.isEmpty()) {
            int first = text.codePointAt(0);
            int upper = Character.toUpperCase(first);
            if (upper != first) {
                text = new String(Character.toChars(upper)) +
                    text.substring(Character.charCount(first));
            }
        }

        if (!hasSentenceEnding(text)) {
            text += containsDevanagari(text) ? "।" : ".";
        }
        return text;
    }

    private static String removeRepeatedAdjacentPhrases(String text) {
        String[] words = text.split(" ");
        List<String> result = new ArrayList<>();
        int i = 0;

        while (i < words.length) {
            int duplicateLength = 0;
            int max = Math.min(3, (words.length - i) / 2);

            for (int length = max; length >= 1; length--) {
                boolean equal = true;
                for (int j = 0; j < length; j++) {
                    if (!canonical(words[i + j]).equals(canonical(words[i + length + j]))) {
                        equal = false;
                        break;
                    }
                }
                if (equal) {
                    duplicateLength = length;
                    break;
                }
            }

            if (duplicateLength > 0) {
                for (int j = 0; j < duplicateLength; j++) {
                    String word = words[i + j];
                    if (j == duplicateLength - 1) {
                        word = word.replaceAll("[,;:]+$", "");
                    }
                    result.add(word);
                }
                i += duplicateLength * 2;
            } else {
                result.add(words[i]);
                i++;
            }
        }

        return String.join(" ", result);
    }

    private static String canonical(String word) {
        return word.toLowerCase(Locale.ROOT).replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}]+$", "");
    }

    private static boolean hasSentenceEnding(String text) {
        if (text.isEmpty()) return false;
        char last = text.charAt(text.length() - 1);
        return last == '.' || last == '!' || last == '?' ||
            last == '।' || last == '॥' || last == '…';
    }

    private static boolean containsDevanagari(String text) {
        for (int i = 0; i < text.length();) {
            int codePoint = text.codePointAt(i);
            if (codePoint >= 0x0900 && codePoint <= 0x097F) return true;
            i += Character.charCount(codePoint);
        }
        return false;
    }
}
