package com.antnewscript.serpdroidassistant;

import android.app.Activity;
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
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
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
        if (!serverInput.getText().toString().trim().isEmpty()) connect();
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
        TextView title = text("Serpdroid Assistente", 20, Color.WHITE);
        title.setPadding(dp(10), 0, 0, 0);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button clear = button("Nova conversa", CARD);
        clear.setOnClickListener(v -> {
            conversation.clear();
            saveConversation();
            renderConversation();
        });
        titleRow.addView(clear);
        root.addView(titleRow);

        TextView intro = text("A IA roda no PC. Conecte-o na mesma Wi-Fi e deixe-o ligado.", 13, 0xffc7c7cc);
        intro.setPadding(0, dp(4), 0, dp(8));
        root.addView(intro);

        serverInput = edit(prefs.getString(KEY_URL, ""), "Endereço do PC, ex.: http://192.168.1.10:8765");
        serverInput.setSingleLine(true);
        serverInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(serverInput, matchWrap());

        LinearLayout pairing = new LinearLayout(this);
        pairing.setGravity(Gravity.CENTER_VERTICAL);
        codeInput = edit(prefs.getString(KEY_CODE, ""), "Código mostrado no PC (modo --lan)");
        codeInput.setSingleLine(true);
        codeInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pairing.addView(codeInput, new LinearLayout.LayoutParams(0, dp(44), 1));
        Button connect = button("Conectar", PURPLE);
        connect.setOnClickListener(v -> connect());
        pairing.addView(connect, new LinearLayout.LayoutParams(-2, dp(44)));
        root.addView(pairing, matchWrap());

        LinearLayout modelRow = new LinearLayout(this);
        modelRow.setGravity(Gravity.CENTER_VERTICAL);
        modelPicker = new Spinner(this);
        modelPicker.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Conecte para carregar modelos"}));
        modelRow.addView(modelPicker, new LinearLayout.LayoutParams(0, dp(44), 1));
        status = text("Conecte ao PC para começar.", 12, 0xffffc0d8);
        status.setPadding(dp(8), 0, 0, 0);
        modelRow.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(modelRow, matchWrap());

        LinearLayout modes = new LinearLayout(this);
        chatMode = button("Conversa", PURPLE);
        taskMode = button("Modo tarefas", CARD);
        chatMode.setOnClickListener(v -> setTasksMode(false));
        taskMode.setOnClickListener(v -> setTasksMode(true));
        modes.addView(chatMode, new LinearLayout.LayoutParams(0, dp(42), 1));
        modes.addView(taskMode, new LinearLayout.LayoutParams(0, dp(42), 1));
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
        compose.setGravity(Gravity.CENTER_VERTICAL);
        messageInput = edit("", "Escreva para o gatinho…");
        messageInput.setSingleLine(true);
        messageInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        messageInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        messageInput.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });
        compose.addView(messageInput, new LinearLayout.LayoutParams(0, dp(48), 1));
        sendButton = button("Enviar", PINK);
        sendButton.setOnClickListener(v -> sendMessage());
        compose.addView(sendButton, new LinearLayout.LayoutParams(-2, dp(48)));
        root.addView(compose);
    }

    private void setTasksMode(boolean enabled) {
        tasksMode = enabled;
        chatMode.setBackgroundColor(enabled ? CARD : PURPLE);
        taskMode.setBackgroundColor(enabled ? PURPLE : CARD);
        status.setText(enabled
                ? "Modo tarefas ajuda a planejar; não controla o celular."
                : "Conversa com o modelo local do PC.");
    }

    private void connect() {
        final String base = serverInput.getText().toString().trim().replaceAll("/+$", "");
        final String code = codeInput.getText().toString().trim();
        if (!base.startsWith("http://") && !base.startsWith("https://")) {
            status.setText("Digite o endereço completo do PC, incluindo http://");
            return;
        }
        prefs.edit().putString(KEY_URL, base).putString(KEY_CODE, code).apply();
        status.setText("Conectando ao PC…");
        worker.execute(() -> {
            try {
                JSONObject result = request("GET", base + "/api/health", null, code);
                JSONArray list = result.optJSONArray("models");
                List<String> found = new ArrayList<>();
                if (list != null) {
                    for (int i = 0; i < list.length(); i++) {
                        String name = list.optString(i);
                        if (!name.isEmpty()) found.add(name);
                    }
                }
                if (found.isEmpty()) throw new Exception("O PC não tem um modelo baixado. No Ollama, execute: ollama pull qwen2.5:3b");
                runOnUiThread(() -> {
                    models = found.toArray(new String[0]);
                    modelPicker.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, models));
                    String saved = prefs.getString(KEY_MODEL, "");
                    for (int i = 0; i < models.length; i++) {
                        if (models[i].equals(saved)) {
                            modelPicker.setSelection(i);
                            break;
                        }
                    }
                    status.setText("Conectado: " + models[modelPicker.getSelectedItemPosition()]);
                });
            } catch (Exception e) {
                runOnUiThread(() -> status.setText(messageOf(e)));
            }
        });
    }

    private void sendMessage() {
        if (busy) return;
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;
        String base = serverInput.getText().toString().trim().replaceAll("/+$", "");
        if (base.isEmpty() || models.length == 0) {
            status.setText("Conecte ao PC e selecione um modelo antes de enviar.");
            return;
        }
        String code = codeInput.getText().toString().trim();
        String model = (String) modelPicker.getSelectedItem();
        try {
            JSONObject user = new JSONObject().put("role", "user").put("content", text);
            conversation.add(user);
            saveConversation();
            messageInput.setText("");
            hideKeyboard();
            addBubble(text, true);
            busy = true;
            sendButton.setEnabled(false);
            status.setText("O gatinho está pensando…");
            JSONArray history = new JSONArray();
            int first = Math.max(0, conversation.size() - 10);
            for (int i = first; i < conversation.size(); i++) history.put(conversation.get(i));
            JSONObject body = new JSONObject()
                    .put("model", model)
                    .put("mode", tasksMode ? "tasks" : "chat")
                    .put("messages", history);
            worker.execute(() -> {
                try {
                    JSONObject response = request("POST", base + "/api/chat", body, code);
                    String answer = response.optString("answer", "").trim();
                    if (answer.isEmpty()) throw new Exception("O modelo não retornou uma resposta.");
                    JSONObject assistant = new JSONObject().put("role", "assistant").put("content", answer);
                    conversation.add(assistant);
                    saveConversation();
                    runOnUiThread(() -> {
                        addBubble(answer, false);
                        status.setText("Resposta do modelo local: " + model);
                        setBusy(false);
                    });
                } catch (Exception e) {
                    runOnUiThread(() -> {
                        status.setText(messageOf(e));
                        setBusy(false);
                    });
                }
            });
        } catch (JSONException e) {
            status.setText("Não consegui preparar a mensagem.");
        }
    }

    private JSONObject request(String method, String address, JSONObject body, String code) throws Exception {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(address).openConnection();
            connection.setRequestMethod(method);
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(180000);
            connection.setRequestProperty("Accept", "application/json");
            if (!code.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + code);
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] bytes = body.toString().getBytes("UTF-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(bytes);
                }
            }
            int statusCode = connection.getResponseCode();
            InputStream input = statusCode >= 200 && statusCode < 300
                    ? connection.getInputStream() : connection.getErrorStream();
            String response = readFully(input);
            JSONObject result = new JSONObject(response);
            if (statusCode < 200 || statusCode >= 300) {
                throw new Exception(result.optString("error", "Erro de conexão (" + statusCode + ")."));
            }
            return result;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private String readFully(InputStream input) throws Exception {
        if (input == null) return "{}";
        try (InputStream stream = input; ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[2048];
            int count;
            while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
            return bytes.toString("UTF-8");
        }
    }

    private void addBubble(String value, boolean user) {
        TextView bubble = text(value, 15, Color.WHITE);
        bubble.setBackgroundColor(user ? PURPLE : CARD);
        bubble.setPadding(dp(12), dp(9), dp(12), dp(9));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                user ? (int) (getResources().getDisplayMetrics().widthPixels * 0.78) : -1, -2);
        params.gravity = user ? Gravity.RIGHT : Gravity.LEFT;
        params.setMargins(dp(2), dp(3), dp(2), dp(3));
        messages.addView(bubble, params);
        messageScroll.post(() -> messageScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void renderConversation() {
        messages.removeAllViews();
        if (conversation.isEmpty()) {
            addBubble("Miau! Conecte ao PC para conversar. O PC precisa estar na mesma Wi-Fi e com o Ollama aberto.", false);
            return;
        }
        for (JSONObject message : conversation) {
            addBubble(message.optString("content"), "user".equals(message.optString("role")));
        }
    }

    private void readConversation() {
        try {
            JSONArray stored = new JSONArray(prefs.getString(KEY_CHAT, "[]"));
            for (int i = Math.max(0, stored.length() - 20); i < stored.length(); i++) {
                JSONObject item = stored.optJSONObject(i);
                if (item == null) continue;
                String role = item.optString("role");
                String content = item.optString("content");
                if (("user".equals(role) || "assistant".equals(role)) && !content.isEmpty()) {
                    conversation.add(new JSONObject().put("role", role).put("content", content));
                }
            }
        } catch (JSONException ignored) {
            prefs.edit().remove(KEY_CHAT).apply();
        }
    }

    private void saveConversation() {
        JSONArray data = new JSONArray();
        int first = Math.max(0, conversation.size() - 20);
        for (int i = first; i < conversation.size(); i++) data.put(conversation.get(i));
        prefs.edit().putString(KEY_CHAT, data.toString()).apply();
    }

    private void setBusy(boolean value) {
        busy = value;
        sendButton.setEnabled(!value);
    }

    private void hideKeyboard() {
        InputMethodManager manager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (manager != null) manager.hideSoftInputFromWindow(messageInput.getWindowToken(), 0);
    }

    private String messageOf(Exception error) {
        String message = error.getMessage();
        return message == null || message.isEmpty() ? "Não consegui falar com o PC." : message;
    }

    private EditText edit(String value, String hint) {
        EditText field = new EditText(this);
        field.setText(value);
        field.setHint(hint);
        field.setHintTextColor(0xffa6a6ad);
        field.setTextColor(Color.WHITE);
        field.setTextSize(14);
        field.setSingleLine(false);
        field.setPadding(dp(10), dp(7), dp(10), dp(7));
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
            canvas.drawPath(head, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Color.BLACK);
            canvas.drawPath(head, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffff5ab0);
            Path ear = new Path();
            ear.moveTo(28, 17); ear.lineTo(43, 34); ear.lineTo(27, 38); ear.close();
            canvas.drawPath(ear, paint);
            ear.reset();
            ear.moveTo(92, 17); ear.lineTo(77, 34); ear.lineTo(93, 38); ear.close();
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
            smile.moveTo(60, 77); smile.quadTo(53, 86, 47, 79);
            smile.moveTo(60, 77); smile.quadTo(67, 86, 73, 79);
            canvas.drawPath(smile, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffff168b);
            Path bow = new Path();
            bow.moveTo(51, 91); bow.lineTo(39, 86); bow.lineTo(42, 101); bow.close();
            canvas.drawPath(bow, paint);
            bow.reset();
            bow.moveTo(69, 91); bow.lineTo(81, 86); bow.lineTo(78, 101); bow.close();
            canvas.drawPath(bow, paint);
            paint.setColor(0xffc20a69);
            canvas.drawCircle(60, 93, 5, paint);
            canvas.restore();
        }
    }
}
