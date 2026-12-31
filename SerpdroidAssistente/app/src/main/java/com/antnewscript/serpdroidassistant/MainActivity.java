package com.antnewscript.serpdroidassistant;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "serpdroid_assistant";
    private static final String KEY_URL = "server_url";
    private static final String KEY_CODE = "pairing_code";
    private static final String KEY_MODEL = "model";
    private static final String KEY_CHAT = "chat";
    private static final int BG = Color.rgb(27, 27, 30);
    private static final int CARD = Color.rgb(44, 44, 48);
    private static final int PINK = Color.rgb(226, 44, 132);
    private static final int PURPLE = Color.rgb(109, 63, 169);
    private static final int MUTED = 0xffc7c7cc;
    private static final int SOFT_PINK = 0xffffc0d8;
    private static final int MAX_HISTORY = 20;
    private static final int MAX_CONTEXT_MESSAGES = 10;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final List<JSONObject> conversation = new ArrayList<>();
    private SharedPreferences prefs;
    private EditText serverInput;
    private EditText codeInput;
    private Spinner modelPicker;
    private EditText messageInput;
    private LinearLayout messages;
    private ScrollView messageScroll;
    private TextView status;
    private Button sendButton;
    private Button chatMode;
    private Button taskMode;
    private boolean tasksMode;
    private boolean busy;
    private boolean suppressModelSave;
    private String[] models = new String[0];

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        readConversation();
        buildScreen();
        renderConversation();
        if (!serverInput.getText().toString().trim().isEmpty()) {
            connect(false);
        }
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(10), dp(14), dp(8));
        root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(new CatView(this), new LinearLayout.LayoutParams(dp(54), dp(54)));

        LinearLayout titleBlock = new LinearLayout(this);
        titleBlock.setOrientation(LinearLayout.VERTICAL);
        titleBlock.setPadding(dp(10), 0, dp(6), 0);
        titleBlock.addView(text("Serpdroid Assistente", 20, Color.WHITE));
        TextView subtitle = text("Companheiro local com Ollama", 12, MUTED);
        titleBlock.addView(subtitle);
        titleRow.addView(titleBlock, new LinearLayout.LayoutParams(0, -2, 1));

        Button clear = button("Nova conversa", CARD);
        clear.setOnClickListener(v -> {
            conversation.clear();
            saveConversation();
            renderConversation();
            showStatus(tasksMode
                    ? "Conversa limpa. O modo tarefas continua ativo."
                    : "Conversa limpa. Pode mandar outra mensagem.");
        });
        titleRow.addView(clear);
        root.addView(titleRow);

        TextView intro = text("A IA roda no seu PC. Conecte o celular na mesma rede Wi-Fi e deixe o PC ligado.", 13, MUTED);
        intro.setPadding(0, dp(4), 0, dp(8));
        root.addView(intro);

        serverInput = edit(prefs.getString(KEY_URL, ""), "Endereço do PC, ex.: http://192.168.1.10:8765");
        serverInput.setSingleLine(true);
        serverInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(serverInput, matchWrap());

        LinearLayout pairing = new LinearLayout(this);
        pairing.setGravity(Gravity.CENTER_VERTICAL);
        codeInput = edit(prefs.getString(KEY_CODE, ""), "Código do PC (modo --lan)");
        codeInput.setSingleLine(true);
        codeInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        LinearLayout.LayoutParams codeParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        codeParams.rightMargin = dp(6);
        pairing.addView(codeInput, codeParams);
        Button connect = button("Conectar", PURPLE);
        connect.setOnClickListener(v -> connect(true));
        pairing.addView(connect, new LinearLayout.LayoutParams(-2, dp(44)));
        root.addView(pairing, matchWrap());

        LinearLayout modelRow = new LinearLayout(this);
        modelRow.setGravity(Gravity.CENTER_VERTICAL);
        modelPicker = new Spinner(this);
        modelPicker.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Conecte para carregar modelos"}));
        modelPicker.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (suppressModelSave || models.length == 0 || position < 0 || position >= models.length) return;
                String selected = models[position];
                prefs.edit().putString(KEY_MODEL, selected).apply();
                if (!busy) {
                    showStatus("Modelo selecionado: " + selected);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        modelRow.addView(modelPicker, new LinearLayout.LayoutParams(0, dp(44), 1));
        status = text("Conecte ao PC para começar.", 12, SOFT_PINK);
        status.setPadding(dp(8), 0, 0, 0);
        modelRow.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(modelRow, matchWrap());

        LinearLayout modes = new LinearLayout(this);
        chatMode = button("Conversa", PURPLE);
        taskMode = button("Modo tarefas", CARD);
        chatMode.setOnClickListener(v -> setTasksMode(false));
        taskMode.setOnClickListener(v -> setTasksMode(true));
        LinearLayout.LayoutParams chatParams = new LinearLayout.LayoutParams(0, dp(42), 1);
        chatParams.rightMargin = dp(4);
        modes.addView(chatMode, chatParams);
        LinearLayout.LayoutParams taskParams = new LinearLayout.LayoutParams(0, dp(42), 1);
        taskParams.leftMargin = dp(4);
        modes.addView(taskMode, taskParams);
        root.addView(modes);

        messageScroll = new ScrollView(this);
        messageScroll.setFillViewport(true);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(dp(2), dp(8), dp(2), dp(8));
        messageScroll.addView(messages);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1);
        scrollParams.topMargin = dp(6);
        root.addView(messageScroll, scrollParams);

        LinearLayout compose = new LinearLayout(this);
        compose.setGravity(Gravity.BOTTOM);
        messageInput = edit("", "Escreva para o gatinho...");
        messageInput.setSingleLine(false);
        messageInput.setMinLines(1);
        messageInput.setMaxLines(4);
        messageInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        messageInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        messageInput.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });
        compose.addView(messageInput, new LinearLayout.LayoutParams(0, -2, 1));
        sendButton = button("Enviar", PINK);
        sendButton.setOnClickListener(v -> sendMessage());
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(-2, dp(48));
        sendParams.leftMargin = dp(6);
        compose.addView(sendButton, sendParams);
        root.addView(compose);
    }

    private void setTasksMode(boolean enabled) {
        tasksMode = enabled;
        chatMode.setBackgroundColor(enabled ? CARD : PURPLE);
        taskMode.setBackgroundColor(enabled ? PURPLE : CARD);
        if (busy) return;
        showStatus(enabled
                ? "Modo tarefas ativo: ajuda a planejar, mas não controla o celular."
                : (models.length > 0 ? "Modo conversa ativo. Modelo: " + currentModel() : "Modo conversa ativo."));
    }

    private void connect(boolean userInitiated) {
        final String base = normalizeServerUrl(serverInput.getText().toString());
        final String code = codeInput.getText().toString().trim();
        if (base.isEmpty()) {
            showStatus("Digite o endereço do PC, por exemplo http://192.168.1.10:8765");
            return;
        }
        serverInput.setText(base);
        prefs.edit().putString(KEY_URL, base).putString(KEY_CODE, code).apply();
        showStatus(userInitiated ? "Conectando ao PC..." : "Reconectando ao PC...");
        worker.execute(() -> {
            try {
                JSONObject result = request("GET", base + "/api/health", null, code);
                JSONArray list = result.optJSONArray("models");
                List<String> found = new ArrayList<>();
                if (list != null) {
                    for (int i = 0; i < list.length(); i++) {
                        String name = list.optString(i).trim();
                        if (!name.isEmpty() && !found.contains(name)) found.add(name);
                    }
                }
                if (found.isEmpty()) {
                    throw new Exception("O PC não informou modelos. No Ollama, rode: ollama pull qwen2.5:3b");
                }
                runOnUiThread(() -> applyModels(found));
            } catch (Exception e) {
                runOnUiThread(() -> showStatus(messageOf(e)));
            }
        });
    }

    private void applyModels(List<String> found) {
        suppressModelSave = true;
        models = found.toArray(new String[0]);
        modelPicker.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, models));
        String saved = prefs.getString(KEY_MODEL, "");
        int selectedIndex = 0;
        for (int i = 0; i < models.length; i++) {
            if (models[i].equals(saved)) {
                selectedIndex = i;
                break;
            }
        }
        modelPicker.setSelection(selectedIndex);
        suppressModelSave = false;
        prefs.edit().putString(KEY_MODEL, models[selectedIndex]).apply();
        showStatus("Conectado. Modelo: " + models[selectedIndex] + " (" + models.length + " disponível(is))");
    }

    private void sendMessage() {
        if (busy) return;
        final String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;

        final String base = normalizeServerUrl(serverInput.getText().toString());
        final String code = codeInput.getText().toString().trim();
        if (base.isEmpty()) {
            showStatus("Conecte ao PC antes de enviar.");
            return;
        }
        if (models.length == 0 || modelPicker.getSelectedItem() == null) {
            showStatus("Conecte ao PC e selecione um modelo antes de enviar.");
            return;
        }

        final String model = String.valueOf(modelPicker.getSelectedItem()).trim();
        if (model.isEmpty()) {
            showStatus("Selecione um modelo antes de enviar.");
            return;
        }

        serverInput.setText(base);
        prefs.edit().putString(KEY_URL, base).putString(KEY_CODE, code).putString(KEY_MODEL, model).apply();

        try {
            JSONObject user = new JSONObject().put("role", "user").put("content", text);
            conversation.add(user);
            trimConversation();
            saveConversation();
            messageInput.setText("");
            hideKeyboard();
            addBubble(text, true);
            scrollToBottom();

            JSONArray history = new JSONArray();
            int first = Math.max(0, conversation.size() - MAX_CONTEXT_MESSAGES);
            for (int i = first; i < conversation.size(); i++) history.put(conversation.get(i));

            JSONObject body = new JSONObject()
                    .put("model", model)
                    .put("mode", tasksMode ? "tasks" : "chat")
                    .put("messages", history);

            busy = true;
            sendButton.setEnabled(false);
            sendButton.setAlpha(0.6f);
            showStatus("O gatinho está pensando...");

            worker.execute(() -> {
                try {
                    JSONObject response = request("POST", base + "/api/chat", body, code);
                    String answer = response.optString("answer", "").trim();
                    if (answer.isEmpty()) {
                        throw new Exception("O modelo não retornou uma resposta.");
                    }
                    JSONObject assistant = new JSONObject().put("role", "assistant").put("content", answer);
                    conversation.add(assistant);
                    trimConversation();
                    saveConversation();
                    runOnUiThread(() -> {
                        addBubble(answer, false);
                        scrollToBottom();
                        showStatus("Resposta recebida de " + model + ".");
                        setBusy(false);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        showStatus(messageOf(e));
                        setBusy(false);
                    });
                }
            });
        } catch (JSONException e) {
            showStatus("Não consegui preparar a mensagem.");
            setBusy(false);
        }
    }

    private JSONObject request(String method, String address, JSONObject body, String code) throws Exception {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(7000);
            connection.setReadTimeout(180000);
            connection.setRequestProperty("Accept", "application/json");
            connection.setRequestProperty("User-Agent", "SerpdroidAssistente/1.1");
            if (code != null && !code.trim().isEmpty()) {
                connection.setRequestProperty("Authorization", "Bearer " + code.trim());
            }
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] bytes = body.toString().getBytes("UTF-8");
                connection.setFixedLengthStreamingMode(bytes.length);
                OutputStream output = connection.getOutputStream();
                try {
                    output.write(bytes);
                } finally {
                    output.close();
                }
            }

            int statusCode = connection.getResponseCode();
            InputStream input = statusCode >= 200 && statusCode < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();
            String response = readFully(input);
            JSONObject result = parseJsonObject(response, statusCode);
            if (statusCode < 200 || statusCode >= 300) {
                throw new Exception(result.optString("error", "Erro de conexão (" + statusCode + ")."));
            }
            return result;
        } catch (java.net.SocketTimeoutException e) {
            throw new Exception("O PC demorou para responder. Confira se o Ollama está rodando.");
        } catch (java.net.UnknownHostException e) {
            throw new Exception("Não encontrei esse endereço. Confira o IP do PC e a rede Wi-Fi.");
        } catch (java.net.ConnectException e) {
            throw new Exception("Não consegui conectar ao PC. Confira o endereço, a porta e o servidor local.");
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private JSONObject parseJsonObject(String response, int statusCode) throws Exception {
        String value = response == null ? "" : response.trim();
        if (value.isEmpty()) {
            if (statusCode >= 200 && statusCode < 300) return new JSONObject();
            throw new Exception("O PC respondeu sem dados (HTTP " + statusCode + ").");
        }
        try {
            return new JSONObject(value);
        } catch (JSONException e) {
            String preview = value.length() > 120 ? value.substring(0, 120) + "..." : value;
            throw new Exception("Resposta inválida do servidor: " + preview);
        }
    }

    private String readFully(InputStream input) throws Exception {
        if (input == null) return "";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            byte[] buffer = new byte[2048];
            int count;
            while ((count = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
        } finally {
            input.close();
        }
        return bytes.toString("UTF-8");
    }

    private void addBubble(String value, boolean user) {
        TextView bubble = text(value, 15, Color.WHITE);
        bubble.setBackgroundColor(user ? PURPLE : CARD);
        bubble.setPadding(dp(12), dp(9), dp(12), dp(9));
        bubble.setTextIsSelectable(true);
        bubble.setOnLongClickListener(v -> {
            copyToClipboard(value);
            return true;
        });

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
        params.gravity = user ? Gravity.RIGHT : Gravity.LEFT;
        params.topMargin = dp(3);
        params.bottomMargin = dp(3);
        params.leftMargin = user ? dp(48) : dp(2);
        params.rightMargin = user ? dp(2) : dp(48);
        messages.addView(bubble, params);
    }

    private void renderConversation() {
        messages.removeAllViews();
        if (conversation.isEmpty()) {
            addBubble("Miau! Conecte ao PC para conversar. O PC precisa estar na mesma rede Wi-Fi e com o Ollama/SerpDesk aberto.", false);
        } else {
            for (JSONObject message : conversation) {
                addBubble(message.optString("content"), "user".equals(message.optString("role")));
            }
        }
        scrollToBottom();
    }

    private void readConversation() {
        conversation.clear();
        try {
            JSONArray stored = new JSONArray(prefs.getString(KEY_CHAT, "[]"));
            for (int i = 0; i < stored.length(); i++) {
                JSONObject item = stored.optJSONObject(i);
                if (item == null) continue;
                String role = item.optString("role");
                String content = item.optString("content");
                if (("user".equals(role) || "assistant".equals(role)) && content != null && !content.trim().isEmpty()) {
                    conversation.add(new JSONObject().put("role", role).put("content", content));
                }
            }
            trimConversation();
        } catch (JSONException ignored) {
            prefs.edit().remove(KEY_CHAT).apply();
        }
    }

    private void saveConversation() {
        JSONArray data = new JSONArray();
        int first = Math.max(0, conversation.size() - MAX_HISTORY);
        for (int i = first; i < conversation.size(); i++) data.put(conversation.get(i));
        prefs.edit().putString(KEY_CHAT, data.toString()).apply();
    }

    private void trimConversation() {
        while (conversation.size() > MAX_HISTORY) {
            conversation.remove(0);
        }
    }

    private void copyToClipboard(String value) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        clipboard.setPrimaryClip(ClipData.newPlainText("Serpdroid Assistente", value));
        Toast.makeText(this, "Mensagem copiada.", Toast.LENGTH_SHORT).show();
    }

    private void setBusy(boolean value) {
        busy = value;
        sendButton.setEnabled(!value);
        sendButton.setAlpha(value ? 0.6f : 1f);
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) {
            manager.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
        }
    }

    private void showStatus(String value) {
        status.setText(value);
    }

    private void scrollToBottom() {
        messageScroll.post(() -> messageScroll.fullScroll(View.FOCUS_DOWN));
    }

    private String currentModel() {
        if (models.length == 0 || modelPicker == null || modelPicker.getSelectedItem() == null) {
            return "nenhum";
        }
        return String.valueOf(modelPicker.getSelectedItem());
    }

    private String normalizeServerUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        if (value.isEmpty()) return "";
        if (!value.startsWith("http://") && !value.startsWith("https://")) {
            value = "http://" + value;
        }
        return value.replaceAll("/+$", "");
    }

    private String messageOf(Exception error) {
        String message = error == null ? null : error.getMessage();
        return (message == null || message.trim().isEmpty())
                ? "Não consegui falar com o PC."
                : message.trim();
    }

    private EditText edit(String value, String hint) {
        EditText field = new EditText(this);
        field.setText(value);
        field.setHint(hint);
        field.setHintTextColor(0xffa6a6ad);
        field.setTextColor(Color.WHITE);
        field.setTextSize(14);
        field.setPadding(dp(10), dp(9), dp(10), dp(9));
        field.setBackgroundColor(CARD);
        return field;
    }

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String label, int color) {
        Button view = new Button(this);
        view.setText(label);
        view.setTextSize(13);
        view.setTextColor(Color.WHITE);
        view.setAllCaps(false);
        view.setBackgroundColor(color);
        view.setPadding(dp(10), dp(6), dp(10), dp(6));
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(5);
        return params;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        worker.shutdownNow();
        super.onDestroy();
    }

    private static class CatView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path head = new Path();

        CatView(Context context) {
            super(context);
            setContentDescription("Gatinho branco com laço rosa");
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float scale = Math.min(getWidth() / 120f, getHeight() / 120f);
            canvas.save();
            canvas.translate((getWidth() - 120 * scale) / 2f, (getHeight() - 120 * scale) / 2f);
            canvas.scale(scale, scale);
            head.reset();
            head.moveTo(20, 42);
            head.lineTo(24, 8);
            head.lineTo(47, 33);
            head.quadTo(60, 43, 73, 33);
            head.lineTo(96, 8);
            head.lineTo(100, 42);
            head.quadTo(115, 52, 115, 72);
            head.quadTo(115, 108, 60, 108);
            head.quadTo(5, 108, 5, 72);
            head.quadTo(5, 52, 20, 42);
            head.close();
            paint.setColor(Color.WHITE);
            paint.setStyle(Paint.Style.FILL);
            canvas.drawPath(head, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Color.BLACK);
            canvas.drawPath(head, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffff5ab0);
            Path ear = new Path();
            ear.moveTo(28, 17);
            ear.lineTo(43, 34);
            ear.lineTo(27, 38);
            ear.close();
            canvas.drawPath(ear, paint);
            ear.reset();
            ear.moveTo(92, 17);
            ear.lineTo(77, 34);
            ear.lineTo(93, 38);
            ear.close();
            canvas.drawPath(ear, paint);

            paint.setColor(Color.BLACK);
            canvas.drawOval(new RectF(32, 54, 45, 70), paint);
            canvas.drawOval(new RectF(75, 54, 88, 70), paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(36, 57, 2.5f, paint);
            canvas.drawCircle(79, 57, 2.5f, paint);

            paint.setColor(Color.BLACK);
            canvas.drawCircle(60, 74, 3.2f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2.4f);
            paint.setStrokeCap(Paint.Cap.ROUND);
            Path smile = new Path();
            smile.moveTo(60, 77);
            smile.quadTo(53, 86, 47, 79);
            smile.moveTo(60, 77);
            smile.quadTo(67, 86, 73, 79);
            canvas.drawPath(smile, paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffff168b);
            Path bow = new Path();
            bow.moveTo(51, 91);
            bow.lineTo(39, 86);
            bow.lineTo(42, 101);
            bow.close();
            canvas.drawPath(bow, paint);
            bow.reset();
            bow.moveTo(69, 91);
            bow.lineTo(81, 86);
            bow.lineTo(78, 101);
            bow.close();
            canvas.drawPath(bow, paint);
            paint.setColor(0xffc20a69);
            canvas.drawCircle(60, 93, 5, paint);
            canvas.restore();
        }
    }
}
