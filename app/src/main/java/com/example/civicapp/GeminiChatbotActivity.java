package com.example.civicapp;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class GeminiChatbotActivity extends AppCompatActivity {

    private RecyclerView rvChat;
    private EditText etMessage;
    private ImageButton btnSend, btnMic;
    private ProgressBar progressBar;
    private ChatAdapter adapter;
    private List<ChatMessage> chatMessages;
    private GenerativeModelFutures model;
    private static final int SPEECH_REQUEST_CODE = 102;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gemini_chatbot);

        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        rvChat = findViewById(R.id.rv_chat);
        etMessage = findViewById(R.id.et_message);
        btnSend = findViewById(R.id.btn_send);
        btnMic = findViewById(R.id.btn_mic);
        progressBar = findViewById(R.id.progress_bar);

        chatMessages = new ArrayList<>();
        adapter = new ChatAdapter(chatMessages);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        rvChat.setLayoutManager(layoutManager);
        rvChat.setAdapter(adapter);

        // Updated working API Key: AIzaSyCF-QVGcy_Q_lY3T6Y7crtNzzUz-v0A0N4
        GenerativeModel gm = new GenerativeModel("gemini-1.5-flash", "AIzaSyCF-QVGcy_Q_lY3T6Y7crtNzzUz-v0A0N4");
        model = GenerativeModelFutures.from(gm);

        btnSend.setOnClickListener(v -> sendMessage());
        btnMic.setOnClickListener(v -> startVoiceInput());
        
        addMessage("Hi! I'm your CivSetu AI assistant. How can I help you improve your city today?", false);
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your query...");
        try {
            startActivityForResult(intent, SPEECH_REQUEST_CODE);
        } catch (Exception e) {
            Toast.makeText(this, "Voice input not supported", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST_CODE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (result != null && !result.isEmpty()) {
                etMessage.setText(result.get(0));
                sendMessage();
            }
        }
    }

    private void sendMessage() {
        String query = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(query)) return;

        addMessage(query, true);
        etMessage.setText("");
        if (progressBar != null) progressBar.setVisibility(View.VISIBLE);

        Content content = new Content.Builder().addText(query).build();
        ListenableFuture<GenerateContentResponse> response = model.generateContent(content);
        
        Executor executor = Executors.newSingleThreadExecutor();
        Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
            @Override
            public void onSuccess(GenerateContentResponse result) {
                runOnUiThread(() -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                    addMessage(result.getText(), false);
                });
            }

            @Override
            public void onFailure(Throwable t) {
                runOnUiThread(() -> {
                    if (progressBar != null) progressBar.setVisibility(View.GONE);
                    addMessage("Sorry, I encountered an error. Please try again.", false);
                    Log.e("Gemini", "Error: " + t.getMessage());
                });
            }
        }, executor);
    }

    private void addMessage(String text, boolean isUser) {
        chatMessages.add(new ChatMessage(text, isUser));
        adapter.notifyItemInserted(chatMessages.size() - 1);
        rvChat.scrollToPosition(chatMessages.size() - 1);
    }

    static class ChatMessage {
        String text;
        boolean isUser;
        ChatMessage(String text, boolean isUser) { this.text = text; this.isUser = isUser; }
    }

    class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int TYPE_USER = 1;
        private static final int TYPE_AI = 2;
        List<ChatMessage> messages;
        ChatAdapter(List<ChatMessage> messages) { this.messages = messages; }

        @Override
        public int getItemViewType(int position) {
            return messages.get(position).isUser ? TYPE_USER : TYPE_AI;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_USER) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_user, parent, false);
                return new UserViewHolder(v);
            } else {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_ai, parent, false);
                return new AIViewHolder(v);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            ChatMessage m = messages.get(position);
            if (holder instanceof UserViewHolder) {
                ((UserViewHolder) holder).tvMessage.setText(m.text);
            } else {
                ((AIViewHolder) holder).tvMessage.setText(m.text);
            }
        }

        @Override
        public int getItemCount() { return messages.size(); }

        class UserViewHolder extends RecyclerView.ViewHolder {
            TextView tvMessage;
            UserViewHolder(View v) { super(v); tvMessage = v.findViewById(R.id.tv_message); }
        }
        class AIViewHolder extends RecyclerView.ViewHolder {
            TextView tvMessage;
            AIViewHolder(View v) { super(v); tvMessage = v.findViewById(R.id.tv_message); }
        }
    }
}