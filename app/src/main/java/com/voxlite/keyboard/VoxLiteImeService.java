package com.voxlite.keyboard;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class VoxLiteImeService extends InputMethodService {
    private static final int MODE_AUTO = 0;
    private static final int MODE_HINDI = 1;
    private static final int MODE_ENGLISH = 2;

    private LinearLayout keyboardRoot;
    private TextView statusText;
    private TextView languageButton;
    private TextView micButton;
    private SpeechRecognizer speechRecognizer;
    private boolean listening = false;
    private boolean shifted = false;
    private int languageMode = MODE_AUTO;
    private int symbolPage = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        SharedPreferences prefs = getSharedPreferences("voxlite", MODE_PRIVATE);
        languageMode = prefs.getInt("language_mode", MODE_AUTO);
    }

    @Override
    public View onCreateInputView() {
        buildKeyboard();
        prepareSpeechRecognizer();
        return keyboardRoot;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        updateLanguageLabel();
        setStatus("Ready");
    }

    @Override
    public void onDestroy() {
        if (speechRecognizer != null) {
            speechRecognizer.cancel();
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        super.onDestroy();
    }

    private void buildKeyboard() {
        if (keyboardRoot == null) {
            keyboardRoot = new LinearLayout(this);
        } else {
            keyboardRoot.removeAllViews();
        }
        keyboardRoot.setOrientation(LinearLayout.VERTICAL);
        keyboardRoot.setPadding(dp(4), dp(4), dp(4), dp(5));
        keyboardRoot.setBackgroundColor(0xFFF0F1F5);

        buildClipboardRow();
        buildVoiceRow();

        if (languageMode == MODE_HINDI) {
            if (symbolPage == 0) buildHindiLetters();
            else buildSymbols();
        } else if (symbolPage == 0) {
            buildEnglishLetters();
        } else {
            buildSymbols();
        }
    }

    private void buildClipboardRow() {
        LinearLayout row = horizontalRow();
        addToolbarKey(row, "Copy", () -> copySelection());
        addToolbarKey(row, "Paste", () -> pasteClipboard());
        addToolbarKey(row, "Cut", () -> cutSelection());
        addToolbarKey(row, "All", () -> {
            InputConnection connection = getCurrentInputConnection();
            if (connection != null) connection.performContextMenuAction(android.R.id.selectAll);
        });
        keyboardRoot.addView(row);
    }

    private void buildVoiceRow() {
        LinearLayout row = horizontalRow();

        languageButton = makeKey("AUTO", 13, 0xFFE0E3EA, 0xFF273044, 0.95f);
        languageButton.setOnClickListener(v -> cycleLanguage());
        row.addView(languageButton, weightedParams(0.95f, dp(46)));

        statusText = new TextView(this);
        statusText.setText("Ready");
        statusText.setTextColor(0xFF606979);
        statusText.setTextSize(11);
        statusText.setGravity(Gravity.CENTER);
        statusText.setMaxLines(2);
        row.addView(statusText, weightedParams(2.1f, dp(46)));

        micButton = new TextView(this);
        micButton.setText("🎙");
        micButton.setTextSize(23);
        micButton.setTextColor(Color.WHITE);
        micButton.setGravity(Gravity.CENTER);
        micButton.setContentDescription("Voice typing microphone");
        micButton.setBackground(circleBackground(0xFFD94B5A));
        LinearLayout.LayoutParams micParams = new LinearLayout.LayoutParams(dp(48), dp(44));
        micParams.setMargins(dp(3), dp(2), dp(3), dp(2));
        row.addView(micButton, micParams);
        micButton.setOnClickListener(v -> toggleListening());

        keyboardRoot.addView(row);
        updateLanguageLabel();
    }

    private void buildEnglishLetters() {
        addSimpleRow(new String[]{"1","2","3","4","5","6","7","8","9","0"}, 1f);
        addSimpleRow(new String[]{"q","w","e","r","t","y","u","i","o","p"}, 1f);
        addSimpleRow(new String[]{"a","s","d","f","g","h","j","k","l"}, 1f, dp(10));
        addSpecialLettersRow();
        LinearLayout bottom = horizontalRow();
        addActionKey(bottom, "?123", 1.35f, 14, () -> { symbolPage = 1; shifted = false; refreshKeyboard(); });
        addActionKey(bottom, ",", 0.75f, 17, () -> insertText(","));
        addActionKey(bottom, "हि", 0.8f, 13, () -> setLanguageMode(MODE_HINDI));
        addActionKey(bottom, "English", 3.2f, 14, () -> insertText(" "));
        addActionKey(bottom, ".", 0.75f, 17, () -> insertText("."));
        addActionKey(bottom, "↵", 1.25f, 18, () -> pressEnter());
        keyboardRoot.addView(bottom);
    }

    private void addSpecialLettersRow() {
        LinearLayout row = horizontalRow();
        addActionKey(row, "⇧", 1.35f, 18, () -> { shifted = !shifted; refreshKeyboard(); });
        String[] letters = {"z","x","c","v","b","n","m"};
        for (String letter : letters) {
            addActionKey(row, displayLetter(letter), 1f, 17, () -> insertLetter(letter));
        }
        addActionKey(row, "⌫", 1.35f, 18, () -> deleteOne());
        keyboardRoot.addView(row);
    }

    private void buildHindiLetters() {
        addSimpleRow(new String[]{"१","२","३","४","५","६","७","८","९","०"}, 1f);
        addSimpleRow(new String[]{"अ","आ","इ","ई","उ","ऊ","ए","ऐ","ओ","औ"}, 1f);
        addSimpleRow(new String[]{"क","ख","ग","घ","ङ","च","छ","ज","झ","ञ"}, 1f);
        addSimpleRow(new String[]{"ट","ठ","ड","ढ","ण","त","थ","द","ध","न"}, 1f);
        addSimpleRow(new String[]{"प","फ","ब","भ","म","य","र","ल","व","श"}, 1f);
        addSimpleRow(new String[]{"ष","स","ह","क्ष","त्र","ज्ञ","ऋ","ँ","ं","ः"}, 1f);
        LinearLayout matras = horizontalRow();
        String[] marks = {"ा","ि","ी","ु","ू","ृ","े","ै","ो","ौ","्","़"};
        for (String mark : marks) {
            addActionKey(matras, mark, 1f, 15, () -> insertText(mark));
        }
        keyboardRoot.addView(matras);

        LinearLayout bottom = horizontalRow();
        addActionKey(bottom, "ABC", 1.15f, 14, () -> setLanguageMode(MODE_ENGLISH));
        addActionKey(bottom, "?123", 1.15f, 14, () -> { symbolPage = 1; refreshKeyboard(); });
        addActionKey(bottom, "।", 0.75f, 18, () -> insertText("।"));
        addActionKey(bottom, "Space", 2.6f, 14, () -> insertText(" "));
        addActionKey(bottom, "⌫", 1.15f, 18, () -> deleteOne());
        addActionKey(bottom, "↵", 1.15f, 18, () -> pressEnter());
        keyboardRoot.addView(bottom);
    }

    private void buildSymbols() {
        addSimpleRow(new String[]{"1","2","3","4","5","6","7","8","9","0"}, 1f);
        if (symbolPage == 1) {
            addSimpleRow(new String[]{"@","#","₹","$","%","&","-","+","(",")"}, 1f);
            addSimpleRow(new String[]{"*","\"","'",":",";","/","!","?","।","॥"}, 1f);
            addSimpleRow(new String[]{"=","_","\\","|","~","<",">","[","]","{"}, 1f);
            addSimpleRow(new String[]{"}","€","£","¥","°","…","—","©","®","™"}, 1f);
        } else {
            addSimpleRow(new String[]{"~","`","|","•","√","π","÷","×","¶","∆"}, 1f);
            addSimpleRow(new String[]{"£","€","¥","^","°","=","{","}","\\","_"}, 1f);
            addSimpleRow(new String[]{"%","©","®","™","✓","[","]","<",">","₹"}, 1f);
            addSimpleRow(new String[]{"।","॥","ँ","ं","ः","़","्","ऽ","ॐ","…"}, 1f);
        }
        LinearLayout bottom = horizontalRow();
        addActionKey(bottom, "ABC", 1.25f, 14, () -> { symbolPage = 0; refreshKeyboard(); });
        addActionKey(bottom, "=\\<", 1.0f, 13, () -> { symbolPage = symbolPage == 1 ? 2 : 1; refreshKeyboard(); });
        addActionKey(bottom, ",", 0.75f, 17, () -> insertText(","));
        addActionKey(bottom, "Space", 2.8f, 14, () -> insertText(" "));
        addActionKey(bottom, ".", 0.75f, 17, () -> insertText("."));
        addActionKey(bottom, "⌫", 1.0f, 18, () -> deleteOne());
        addActionKey(bottom, "↵", 1.1f, 18, () -> pressEnter());
        keyboardRoot.addView(bottom);
    }

    private void addSimpleRow(String[] labels, float weight) {
        addSimpleRow(labels, weight, 0);
    }

    private void addSimpleRow(String[] labels, float weight, int sideInset) {
        LinearLayout row = horizontalRow();
        if (sideInset > 0) {
            row.setPadding(sideInset, 0, sideInset, 0);
        }
        for (String label : labels) {
            addActionKey(row, label, weight, label.length() > 1 ? 14 : 17, () -> handleKey(label));
        }
        keyboardRoot.addView(row);
    }

    private void handleKey(String label) {
        if ("⇧".equals(label)) {
            shifted = !shifted;
            refreshKeyboard();
        } else if ("⌫".equals(label)) {
            deleteOne();
        } else if ("↵".equals(label)) {
            pressEnter();
        } else if ("?123".equals(label)) {
            symbolPage = 1;
            refreshKeyboard();
        } else if ("ABC".equals(label)) {
            symbolPage = 0;
            refreshKeyboard();
        } else if ("Space".equals(label) || "English".equals(label)) {
            insertText(" ");
        } else if (languageMode != MODE_HINDI && label.matches("[a-zA-Z]")) {
            insertLetter(label);
        } else {
            insertText(label);
        }
    }

    private void insertLetter(String letter) {
        insertText(shifted ? letter.toUpperCase(Locale.ROOT) : letter);
        if (shifted) {
            shifted = false;
            refreshKeyboard();
        }
    }

    private String displayLetter(String letter) {
        return shifted ? letter.toUpperCase(Locale.ROOT) : letter;
    }

    private void addToolbarKey(LinearLayout row, String label, Runnable action) {
        TextView key = makeKey(label, 12, 0xFFE0E3EA, 0xFF374052, 1f);
        key.setOnClickListener(v -> action.run());
        row.addView(key, weightedParams(1f, dp(34)));
    }

    private void addActionKey(LinearLayout row, String label, float weight, int size, Runnable action) {
        boolean enter = "↵".equals(label);
        boolean special = enter || "⌫".equals(label) || "⇧".equals(label) ||
            "?123".equals(label) || "ABC".equals(label) || "Space".equals(label) ||
            "English".equals(label) || "हि".equals(label) || "=\\<".equals(label);
        int background = enter ? 0xFFD94B5A : (special ? 0xFFDDE1E9 : 0xFFFFFFFF);
        int foreground = enter ? Color.WHITE : 0xFF242B38;
        TextView key = makeKey(label, size, background, foreground, weight);
        key.setOnClickListener(v -> action.run());
        row.addView(key, weightedParams(weight, dp(43)));
    }

    private TextView makeKey(String label, int size, int background, int foreground, float ignoredWeight) {
        TextView key = new TextView(this);
        key.setText(label);
        key.setTextSize(size);
        key.setTextColor(foreground);
        key.setGravity(Gravity.CENTER);
        key.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        key.setSingleLine(true);
        key.setBackground(roundedBackground(background, dp(6)));
        key.setPadding(dp(1), 0, dp(1), 0);
        return key;
    }

    private LinearLayout horizontalRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        return row;
    }

    private LinearLayout.LayoutParams weightedParams(float weight, int height) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, height, weight);
        params.setMargins(dp(2), dp(1), dp(2), dp(1));
        return params;
    }

    private GradientDrawable roundedBackground(int color, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private GradientDrawable circleBackground(int color) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setShape(GradientDrawable.OVAL);
        return drawable;
    }

    private void cycleLanguage() {
        int next = (languageMode + 1) % 3;
        setLanguageMode(next);
    }

    private void setLanguageMode(int mode) {
        languageMode = mode;
        getSharedPreferences("voxlite", MODE_PRIVATE).edit().putInt("language_mode", mode).apply();
        symbolPage = 0;
        updateLanguageLabel();
        refreshKeyboard();
    }

    private void updateLanguageLabel() {
        if (languageButton == null) return;
        if (languageMode == MODE_HINDI) languageButton.setText("हिंदी");
        else if (languageMode == MODE_ENGLISH) languageButton.setText("EN");
        else languageButton.setText("AUTO");
    }

    private void refreshKeyboard() {
        if (keyboardRoot == null) return;
        buildKeyboard();
    }

    private void insertText(String text) {
        InputConnection connection = getCurrentInputConnection();
        if (connection != null) {
            connection.commitText(text, 1);
        } else {
            showToast("Tap a text box first");
        }
    }

    private void deleteOne() {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        CharSequence before = connection.getTextBeforeCursor(2, 0);
        if (before != null && before.length() >= 2 &&
            Character.isLowSurrogate(before.charAt(before.length() - 1)) &&
            Character.isHighSurrogate(before.charAt(before.length() - 2))) {
            connection.deleteSurroundingText(2, 0);
        } else {
            connection.deleteSurroundingText(1, 0);
        }
    }

    private void pressEnter() {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) return;
        EditorInfo info = getCurrentInputEditorInfo();
        if (info != null) {
            int action = info.imeOptions & EditorInfo.IME_MASK_ACTION;
            if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                if (connection.performEditorAction(action)) return;
            }
        }
        connection.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
        connection.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
    }

    private void copySelection() {
        InputConnection connection = getCurrentInputConnection();
        if (connection != null && !connection.performContextMenuAction(android.R.id.copy)) {
            showToast("Select text first, then copy");
        }
    }

    private void cutSelection() {
        InputConnection connection = getCurrentInputConnection();
        if (connection != null && !connection.performContextMenuAction(android.R.id.cut)) {
            showToast("Select text first, then cut");
        }
    }

    private void pasteClipboard() {
        InputConnection connection = getCurrentInputConnection();
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (connection == null) return;
        if (clipboard != null && clipboard.hasPrimaryClip() && clipboard.getPrimaryClip().getItemCount() > 0) {
            CharSequence text = clipboard.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (text != null) connection.commitText(text, 1);
        } else {
            connection.performContextMenuAction(android.R.id.paste);
        }
    }

    private void prepareSpeechRecognizer() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setStatus("Speech service unavailable");
            return;
        }
        if (speechRecognizer != null) return;

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) { setStatus("Listening…"); }
            @Override public void onBeginningOfSpeech() { setStatus("Speak now…"); }
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() { setStatus("Processing…"); }
            @Override public void onError(int error) {
                listening = false;
                updateMicAppearance();
                setStatus(errorMessage(error));
            }
            @Override public void onResults(Bundle results) {
                listening = false;
                updateMicAppearance();
                ArrayList<String> matches = results == null ? null :
                    results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches == null || matches.isEmpty()) {
                    setStatus("No speech recognised");
                    return;
                }
                insertTranscription(matches.get(0));
            }
            @Override public void onPartialResults(Bundle partialResults) {
                ArrayList<String> matches = partialResults == null ? null :
                    partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (matches != null && !matches.isEmpty()) setStatus(matches.get(0));
            }
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void toggleListening() {
        if (listening) {
            if (speechRecognizer != null) {
                setStatus("Finishing…");
                speechRecognizer.stopListening();
            }
            return;
        }

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            setStatus("Allow mic in VoxLite app first");
            showToast("Open VoxLite Keyboard app and allow microphone permission");
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            setStatus("Speech service unavailable");
            showToast("Install or enable a speech recognition service on Android");
            return;
        }

        prepareSpeechRecognizer();
        if (speechRecognizer == null) return;

        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        // Do not force offline mode: many Android 10 phones do not have
        // Hindi/English offline speech packs installed. Let the installed
        // recognition provider use its available recognition service.

        if (languageMode == MODE_HINDI) {
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN");
        } else if (languageMode == MODE_ENGLISH) {
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        }

        try {
            listening = true;
            updateMicAppearance();
            setStatus("Starting…");
            speechRecognizer.startListening(intent);
        } catch (Exception e) {
            listening = false;
            updateMicAppearance();
            setStatus("Could not start speech");
            showToast("Speech recognition could not start on this phone");
        }
    }

    private void insertTranscription(String raw) {
        InputConnection connection = getCurrentInputConnection();
        if (connection == null) {
            setStatus("Text field closed");
            return;
        }

        CharSequence before = connection.getTextBeforeCursor(300, 0);
        String previous = before == null ? "" : before.toString();
        String trimmedPrevious = previous.trim();
        boolean newSentence = trimmedPrevious.isEmpty() ||
            endsWithSentenceMark(trimmedPrevious.charAt(trimmedPrevious.length() - 1));

        String cleaned = SpeechTextCleaner.clean(raw, newSentence);
        if (cleaned.isEmpty()) {
            setStatus("No text to insert");
            return;
        }

        boolean needsSpace = previous.length() > 0 &&
            !Character.isWhitespace(previous.charAt(previous.length() - 1)) &&
            Character.isLetterOrDigit(cleaned.charAt(0));
        connection.commitText((needsSpace ? " " : "") + cleaned, 1);
        setStatus("Inserted");
    }

    private boolean endsWithSentenceMark(char c) {
        return c == '.' || c == '!' || c == '?' || c == '।' || c == '॥';
    }

    private String errorMessage(int error) {
        switch (error) {
            case SpeechRecognizer.ERROR_NO_MATCH: return "No speech recognised";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT: return "No speech heard";
            case SpeechRecognizer.ERROR_NETWORK:
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT: return "Speech service needs network";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS: return "Microphone permission missing";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY: return "Recognizer busy; try again";
            case SpeechRecognizer.ERROR_AUDIO: return "Microphone audio error";
            case SpeechRecognizer.ERROR_CLIENT: return "Speech service stopped; tap mic again";
            case SpeechRecognizer.ERROR_SERVER: return "Speech server error; check connection";
            case SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED: return "Language not supported by speech service";
            case SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE: return "Language pack unavailable";
            default: return "Speech error (" + error + ")";
        }
    }

    private void updateMicAppearance() {
        if (micButton != null) micButton.setBackground(circleBackground(listening ? 0xFFB83242 : 0xFFD94B5A));
    }

    private void setStatus(String message) {
        if (statusText != null) statusText.setText(message);
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
