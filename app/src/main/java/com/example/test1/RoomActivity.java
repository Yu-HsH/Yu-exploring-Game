package com.example.test1;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.json.JSONArray;
import org.json.JSONException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;
import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;

public class RoomActivity extends AppCompatActivity {
    private RecyclerView userListRecyclerView;
    private UserListAdapter userListAdapter;
    private List<String> userList;
    private String serverAddress;
    private Socket mSocket;
    private String roomName;
    private String userName;
    private String ownerName;
    private Button startGameButton;
    private Button leaveButton;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.room);
        serverAddress=getIntent().getStringExtra("serverAddress");
        roomName = getIntent().getStringExtra("roomName");
        userName = getIntent().getStringExtra("userID");
        ownerName = getIntent().getStringExtra("ownerName");

        TextView roomTitleTextView = findViewById(R.id.roomTitle);
        roomTitleTextView.setText(roomName);

        userListRecyclerView = findViewById(R.id.userList);
        userListRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        userList = new ArrayList<>();
        userListAdapter = new UserListAdapter(userList);
        userListRecyclerView.setAdapter(userListAdapter);

        startGameButton = findViewById(R.id.startGameButton);
        leaveButton = findViewById(R.id.leaveButton);

        if (!userName.equals(ownerName)) {
            startGameButton.setEnabled(false);
        }

        startGameButton.setOnClickListener(v -> {
            mSocket.emit("startGame", roomName);
        });

        leaveButton.setOnClickListener(v -> {
            mSocket.emit("leaveRoom", roomName, userName);
            finish();
        });

        try {
            mSocket = IO.socket(serverAddress);
            mSocket.connect();
            mSocket.emit("joinRoom", roomName, userName);

            mSocket.on("userJoined", new Emitter.Listener() {
                @Override
                public void call(Object... args) {
                    String newUser = (String) args[0];
                    runOnUiThread(() -> addUser(newUser));
                }
            });

            mSocket.on("userLeft", new Emitter.Listener() {
                @Override
                public void call(Object... args) {
                    String leftUser = (String) args[0];
                    runOnUiThread(() -> removeUser(leftUser));
                }
            });

            mSocket.on("initialUsers", new Emitter.Listener() {
                @Override
                public void call(Object... args) {
                    JSONArray initialUsersArray = (JSONArray) args[0];
                    List<String> initialUsers = new ArrayList<>();
                    for (int i = 0; i < initialUsersArray.length(); i++) {
                        try {
                            initialUsers.add(initialUsersArray.getString(i));
                        } catch (JSONException e) {
                            Log.e("RoomActivity", "Error parsing initial users JSON: " + e.getMessage());
                        }
                    }
                    runOnUiThread(() -> {
                        userList.clear();
                        userList.addAll(initialUsers);
                        userListAdapter.notifyDataSetChanged();
                    });
                }
            });

            mSocket.on("gameStarted", new Emitter.Listener() {
                @Override
                public void call(Object... args) {
                    runOnUiThread(() -> {
                        Intent intent = new Intent(RoomActivity.this, InGameActivity.class);
                        intent.putExtra("roomName", roomName);
                        intent.putExtra("userID", userName);
                        startActivity(intent);
                        finish();
                    });
                }
            });

            mSocket.on("connect_error", new Emitter.Listener() {
                @Override
                public void call(Object... args) {
                    Log.e("RoomActivity", "Connection error: " + args[0]);
                }
            });

        } catch (URISyntaxException e) {
            Log.e("RoomActivity", "Socket connection error: " + e.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mSocket != null) {
            mSocket.disconnect();
            mSocket.close();
        }
    }

    private void addUser(String userName) {
        userList.add(userName);
        userListAdapter.notifyItemInserted(userList.size() - 1);
    }

    private void removeUser(String userName) {
        int index = userList.indexOf(userName);
        if (index != -1) {
            userList.remove(index);
            userListAdapter.notifyItemRemoved(index);
        }
    }
}
