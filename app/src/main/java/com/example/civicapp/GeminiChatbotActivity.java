package com.example.civicapp;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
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
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class GeminiChatbotActivity extends AppCompatActivity {

    private RecyclerView rvChat;
    private EditText etMessage;
    private ImageButton btnSend;
    private ProgressBar progressBar;
    private ChatAdapter adapter;
    private List<ChatMessage> chatMessages;
    private GenerativeModelFutures model;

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
        progressBar = findViewById(R.id.progress_bar);

        chatMessages = new ArrayList<>();
        adapter = new ChatAdapter(chatMessages);
        rvChat.setLayoutManager(new LinearLayoutManager(this));
        rvChat.setAdapter(adapter);

        // Initialize Gemini with the updated API Key
        GenerativeModel gm = new GenerativeModel("gemini-1.5-flash", "AIzaSyAtQaE8ORHe7wF569BHw_BxBTZPo3JiNsg");
        model = GenerativeModelFutures.from(gm);

        btnSend.setOnClickListener(v -> sendMessage());
        
        // Initial AI message
        addMessage("Hi! I'm your CivSetu AI assistant. How can I help you improve your city today?", false);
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
                    Toast.makeText(GeminiChatbotActivity.this, "AI error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }, executor);
    }

    private void addMessage(String text, boolean isUser) {
        chatMessages.add(new ChatMessage(text, isUser));
        adapter.notifyItemInserted(chatMessages.size() - 1);
        rvChat.scrollToPosition(chatMessages.size() - 1);
    }

    // Small internal classes for Chat
    static class ChatMessage {
        String text;
        boolean isUser;
        ChatMessage(String text, boolean isUser) { this.text = text; this.isUser = isUser; }
    }

    static class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {
        List<ChatMessage> messages;
        ChatAdapter(List<ChatMessage> messages) { this.messages = messages; }
        @NonNull
        @Override
        public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
            return new ChatViewHolder(v);
        }
        @Override
        public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
            ChatMessage m = messages.get(position);
            TextView tv = (TextView) holder.itemView;
            tv.setText((m.isUser ? "You: " : "AI: ") + m.text);
            tv.setPadding(32, 16, 32, 16);
        }
        @Override
        public int getItemCount() { return messages.size(); }
        static class ChatViewHolder extends RecyclerView.ViewHolder {
            ChatViewHolder(View v) { super(v); }
        }
    }
}